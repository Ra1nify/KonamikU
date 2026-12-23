package org.cf0x.konamiku.system

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import org.cf0x.konamiku.util.KonamikuLog as Log
import org.cf0x.konamiku.util.ignore
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.MutableStateFlow
import org.cf0x.konamiku.MainActivity
import org.cf0x.konamiku.R
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads the update APK, then lets the user pick how to install it.
 *
 * It runs as a foreground service because the download can take minutes on a
 * cold mirror and the app may be backgrounded meanwhile. Progress lives in the
 * notification as well as in [state] so the Activity can drive an in-app
 * progress dialog. Once the download finishes, the service stops and publishes
 * [Phase.READY]; the user then chooses normal install, root install (when
 * available), or saving the APK through SAF.
 */
class UpdateDownloadService : Service() {

    /** Why an operation stopped, so the UI can phrase the recovery correctly. */
    enum class FailureKind { TIMEOUT, NOT_FOUND, NETWORK, HTTP, PERMISSION, INSTALL, ROOT_INSTALL }

    enum class Phase { IDLE, DOWNLOADING, READY, INSTALLING, FAILED }

    /**
     * Observable update state.
     *
     * A notification alone cannot offer "install / root / save / retry", so the
     * service publishes outcomes here and the Activity renders the dialogs.
     * [apkPath] is kept across READY and FAILED so install failures never force
     * a re-download.
     */
    data class State(
        val phase: Phase = Phase.IDLE,
        val percent: Int = 0,
        val kind: FailureKind? = null,
        val message: String? = null,
        /** The URL that was attempted last — used by "open in browser". */
        val sourceUrl: String? = null,
        /** Unmirrored download URL, kept so a failed download can be retried. */
        val fallbackUrl: String? = null,
        /** Downloaded APK in cacheDir; preserved for retry / root / SAF fallback. */
        val apkPath: String? = null,
        /** Version name reported by update.json, used for the SAF file name. */
        val version: String? = null,
        val rootAvailable: Boolean = false,
        val installingViaRoot: Boolean = false
    )

    companion object {
        private const val TAG = "KonamikU-Download"

        private const val CHANNEL_ID = "konamiku_update_download"
        private const val NOTIF_ID = 2002
        private const val NOTIF_ID_FAILED = 2003
        private const val NOTIF_ID_READY = 2004

        private const val APK_FILE_NAME = "update-package.apk"

        private const val ACTION_START = "org.cf0x.konamiku.action.START_DOWNLOAD"
        private const val ACTION_CANCEL = "org.cf0x.konamiku.action.CANCEL_DOWNLOAD"
        private const val ACTION_INSTALL = "org.cf0x.konamiku.action.INSTALL_DOWNLOAD"
        private const val ACTION_INSTALL_ROOT = "org.cf0x.konamiku.action.INSTALL_ROOT"

        const val EXTRA_URL = "url"
        const val EXTRA_FALLBACK_URL = "fallback_url"
        const val EXTRA_VERSION = "version"

        private const val CONNECT_TIMEOUT_MS = 15_000
        /** Abort when the progress bar has not advanced for this long. */
        private const val STALL_TIMEOUT_MS = 30_000L
        /** Hard ceiling for a single transfer attempt. */
        private const val TOTAL_TIMEOUT_MS = 10 * 60_000L
        private const val BUFFER_SIZE = 64 * 1024

        /** Read by the settings screen to drive the progress, install and failure dialogs. */
        val state = MutableStateFlow(State())

        /**
         * Cancel signal shared by the static [cancel] entry point (used by the
         * settings UI) and the in-service [ACTION_CANCEL] handler. A plain
         * stopService() cannot interrupt a blocking read, so the flag must be
         * set *before* the service is torn down or the download can finish and
         * install the APK after the user cancelled.
         */
        @Volatile
        private var cancelRequested = false

        /**
         * True while an Activity is visible. Failures are surfaced by the
         * in-app dialog when this is set, so notifications are only posted
         * when the user is elsewhere and would otherwise miss them.
         */
        @Volatile
        private var uiVisible = false

        /**
         * Set when a normal install was requested without the unknown-sources
         * permission. Returning from the permission screen automatically
         * retries the install without making the user tap Install again.
         */
        @Volatile
        private var pendingInstallAfterPermission = false

        fun setUiVisible(visible: Boolean) {
            uiVisible = visible
        }

        /** Called from MainActivity.onResume after returning from system settings. */
        fun onUiResumed(context: Context) {
            if (!pendingInstallAfterPermission) return
            val current = state.value
            if (current.phase != Phase.READY && current.phase != Phase.FAILED) {
                pendingInstallAfterPermission = false
                return
            }
            val path = current.apkPath
            if (path.isNullOrBlank() || !File(path).isFile) {
                pendingInstallAfterPermission = false
                return
            }
            if (!UpdateInstaller.canInstall(context)) return
            pendingInstallAfterPermission = false
            cancelNotifications(context)
            context.startForegroundService(
                Intent(context, UpdateDownloadService::class.java).setAction(ACTION_INSTALL)
            )
        }

        /** Started by the UI with the resolved (possibly mirrored) URL. */
        fun start(context: Context, url: String, fallbackUrl: String, version: String) {
            cancelNotifications(context)
            pendingInstallAfterPermission = false
            state.value = State(
                phase = Phase.DOWNLOADING,
                percent = 0,
                sourceUrl = url,
                fallbackUrl = fallbackUrl,
                version = version
            )
            val intent = Intent(context, UpdateDownloadService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_URL, url)
                putExtra(EXTRA_FALLBACK_URL, fallbackUrl)
                putExtra(EXTRA_VERSION, version)
            }
            context.startForegroundService(intent)
        }

        /** User asked to install the already downloaded APK normally. */
        fun installNormal(context: Context) {
            val current = state.value
            val path = current.apkPath
            if (path.isNullOrBlank() || !File(path).isFile) {
                val msg = context.getString(R.string.update_err_apk_missing)
                state.update {
                    it.copy(
                        phase = Phase.FAILED,
                        percent = 0,
                        kind = FailureKind.INSTALL,
                        message = msg,
                        installingViaRoot = false
                    )
                }
                notifyInstallFailure(context, msg)
                return
            }
            if (!UpdateInstaller.canInstall(context)) {
                pendingInstallAfterPermission = true
                state.update {
                    it.copy(
                        phase = Phase.READY,
                        percent = 100,
                        kind = FailureKind.PERMISSION,
                        message = context.getString(R.string.update_err_permission),
                        installingViaRoot = false
                    )
                }
                UpdateInstaller.requestInstallPermission(context)
                return
            }
            pendingInstallAfterPermission = false
            cancelNotifications(context)
            context.startForegroundService(
                Intent(context, UpdateDownloadService::class.java).setAction(ACTION_INSTALL)
            )
        }

        /** User explicitly chose "Install via root" after the download completed. */
        fun installRoot(context: Context) {
            val current = state.value
            val path = current.apkPath
            if (path.isNullOrBlank() || !File(path).isFile) {
                val msg = context.getString(R.string.update_err_apk_missing)
                state.update {
                    it.copy(
                        phase = Phase.FAILED,
                        percent = 0,
                        kind = FailureKind.INSTALL,
                        message = msg,
                        installingViaRoot = false
                    )
                }
                notifyInstallFailure(context, msg)
                return
            }
            pendingInstallAfterPermission = false
            cancelNotifications(context)
            context.startForegroundService(
                Intent(context, UpdateDownloadService::class.java).setAction(ACTION_INSTALL_ROOT)
            )
        }

        /** Cancels an in-flight download and discards the partial file. */
        fun cancel(context: Context) {
            cancelRequested = true
            pendingInstallAfterPermission = false
            state.value = State()
            cancelNotifications(context)
            runCatching { File(context.cacheDir, APK_FILE_NAME).delete() }.ignore()
            context.stopService(Intent(context, UpdateDownloadService::class.java))
        }

        /** Dismisses READY/FAILED and deletes the cached APK. */
        fun dismiss(context: Context) {
            val path = state.value.apkPath
            UpdateInstaller.cleanup(context, path)
            pendingInstallAfterPermission = false
            cancelNotifications(context)
            state.value = State()
        }

        /**
         * PackageInstaller reports its result after the download service has
         * already stopped. Publish the terminal state first so the settings
         * screen can show the fallback dialog even while the app is in front;
         * the notification is only the background fallback.
         */
        fun publishInstallFailure(
            context: Context,
            message: String?,
            kind: FailureKind = FailureKind.INSTALL
        ) {
            pendingInstallAfterPermission = false
            val fallback = context.getString(
                if (kind == FailureKind.ROOT_INSTALL) R.string.update_err_root
                else R.string.update_err_install
            )
            val resolved = message?.trim()?.takeIf { it.isNotEmpty() } ?: fallback
            state.update {
                it.copy(
                    phase = Phase.FAILED,
                    percent = 0,
                    kind = kind,
                    message = resolved,
                    installingViaRoot = false
                )
            }
            NotificationManagerCompat.from(context).cancel(NOTIF_ID)
            notifyInstallFailure(context, resolved)
        }

        /** Called by [UpdateInstallReceiver] when PackageInstaller reports success. */
        fun onInstallSucceeded(context: Context) {
            val path = state.value.apkPath ?: File(context.cacheDir, APK_FILE_NAME).absolutePath
            UpdateInstaller.cleanup(context, path)
            pendingInstallAfterPermission = false
            cancelNotifications(context)
            state.value = State()
        }

        private fun cancelNotifications(context: Context) {
            runCatching {
                val nm = NotificationManagerCompat.from(context)
                nm.cancel(NOTIF_ID)
                nm.cancel(NOTIF_ID_FAILED)
                nm.cancel(NOTIF_ID_READY)
            }.ignore()
        }

        /** Posts a failure notification that survives the service being stopped. */
        fun notifyInstallFailure(context: Context, message: String?) {
            // The in-app dialog already explains this when the Activity is up;
            // duplicating it as a notification just adds noise.
            if (uiVisible) {
                Log.d(TAG, "UI visible, skipping failure notification")
                return
            }
            ensureChannel(context)
            val content = message ?: context.getString(R.string.update_install_failed_desc)
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_warning)
                .setContentTitle(context.getString(R.string.update_install_failed))
                .setContentText(content)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(
                    PendingIntent.getActivity(
                        context,
                        3,
                        Intent(context, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )

            runCatching {
                NotificationManagerCompat.from(context).notify(NOTIF_ID_FAILED, builder.build())
            }.ignore()
        }

        private fun notifyReady(context: Context, version: String) {
            if (uiVisible) return
            ensureChannel(context)
            val content = if (version.isBlank()) {
                context.getString(R.string.update_ready_notif_generic)
            } else {
                context.getString(R.string.update_ready_notif, version)
            }
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentTitle(context.getString(R.string.update_ready_title))
                .setContentText(content)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(
                    PendingIntent.getActivity(
                        context,
                        2,
                        Intent(context, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )

            runCatching {
                NotificationManagerCompat.from(context).notify(NOTIF_ID_READY, builder.build())
            }.ignore()
        }

        private fun ensureChannel(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.notif_channel_update),
                        NotificationManager.IMPORTANCE_LOW
                    ).apply { setShowBadge(false) }
                )
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                Log.i(TAG, "Cancelled by user")
                cancelRequested = true
                pendingInstallAfterPermission = false
                job?.cancel()
                // Reset first: the settings screen renders its progress dialog
                // from this state and cannot dismiss it itself, so a cancel that
                // left the phase at DOWNLOADING kept the dialog on screen with
                // no way out short of killing the process.
                state.value = State()
                finishForeground()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val url = intent.getStringExtra(EXTRA_URL)
                val fallback = intent.getStringExtra(EXTRA_FALLBACK_URL).orEmpty()
                val version = intent.getStringExtra(EXTRA_VERSION).orEmpty()
                if (url.isNullOrBlank()) {
                    Log.e(TAG, "No URL supplied")
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForegroundCompat(getString(R.string.update_downloading, 0), showCancel = true)
                cancelRequested = false
                pendingInstallAfterPermission = false
                state.value = State(
                    phase = Phase.DOWNLOADING,
                    percent = 0,
                    sourceUrl = url,
                    fallbackUrl = fallback,
                    version = version
                )
                job?.cancel()
                job = scope.launch { run(url, fallback, version) }
            }
            ACTION_INSTALL -> {
                startForegroundCompat(getString(R.string.update_installing), showCancel = false)
                cancelRequested = false
                job?.cancel()
                job = scope.launch { runNormalInstall() }
            }
            ACTION_INSTALL_ROOT -> {
                startForegroundCompat(getString(R.string.update_installing_root), showCancel = false)
                cancelRequested = false
                job?.cancel()
                job = scope.launch { runRootInstall() }
            }
            else -> {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun run(url: String, fallbackUrl: String, version: String) {
        val dest = File(cacheDir, APK_FILE_NAME)
        runCatching { if (dest.exists()) dest.delete() }.ignore()
        if (cancelRequested) return

        // Failure reasons stay on the stack: a second tap on "retry" starts a
        // new coroutine while the old one may still be unwinding, and a shared
        // field would let the two clobber each other's result.
        var failure = download(url, dest)
        // A cancel may land while a blocking read is unwinding. Bail out before
        // any fallback attempt can start.
        if (cancelRequested) {
            runCatching { dest.delete() }.ignore()
            return
        }
        if (failure != null && fallbackUrl.isNotBlank() && fallbackUrl != url) {
            // Mirror unreachable (or truncated): retry once against the
            // direct GitHub link before surfacing the failure.
            Log.w(TAG, "Primary URL failed ($failure), retrying fallback: $fallbackUrl")
            updateProgress(
                getString(R.string.update_downloading_retry, 0),
                0,
                true,
                showCancel = true
            )
            failure = download(fallbackUrl, dest)
        }
        if (cancelRequested) {
            runCatching { dest.delete() }.ignore()
            return
        }
        if (failure != null) {
            Log.e(TAG, "Download failed: $failure")
            // Publish a failure the UI can act on (retry / browser).
            fail(failure, url, dest)
            return
        }
        publishReady(dest, url, version)
    }

    /**
     * Download finished: keep the APK and publish READY so the user chooses
     * between normal install, root install (when available) and SAF export.
     */
    private suspend fun publishReady(dest: File, sourceUrl: String, version: String) {
        if (cancelRequested) {
            runCatching { dest.delete() }.ignore()
            return
        }
        // Root availability decides whether "Install via root" is offered.
        // detectRoot() is cached briefly and must not crash the update flow.
        val rootAvailable = try {
            StatusDetector.detectRoot().available
        } catch (_: Exception) {
            false
        }
        if (cancelRequested) {
            runCatching { dest.delete() }.ignore()
            return
        }
        state.update {
            it.copy(
                phase = Phase.READY,
                percent = 100,
                kind = null,
                message = null,
                sourceUrl = sourceUrl,
                apkPath = dest.absolutePath,
                version = version,
                rootAvailable = rootAvailable,
                installingViaRoot = false
            )
        }
        NotificationManagerCompat.from(this).cancel(NOTIF_ID)
        finishForeground()
        notifyReady(this, version)
        stopSelf()
    }

    private suspend fun runNormalInstall() {
        val current = state.value
        val path = current.apkPath
        if (path.isNullOrBlank() || !File(path).isFile) {
            finishInstallFailure(getString(R.string.update_err_apk_missing))
            return
        }
        if (!UpdateInstaller.canInstall(this)) {
            pendingInstallAfterPermission = true
            state.update {
                it.copy(
                    phase = Phase.READY,
                    percent = 100,
                    kind = FailureKind.PERMISSION,
                    message = getString(R.string.update_err_permission),
                    installingViaRoot = false
                )
            }
            UpdateInstaller.requestInstallPermission(this)
            finishForeground()
            stopSelf()
            return
        }
        pendingInstallAfterPermission = false
        state.update {
            it.copy(
                phase = Phase.INSTALLING,
                percent = 100,
                kind = null,
                message = getString(R.string.update_installing),
                installingViaRoot = false
            )
        }
        updateProgress(getString(R.string.update_installing), 0, true, showCancel = false)
        val result = UpdateInstaller.install(this, path)
        if (!result.committed) {
            finishInstallFailure(result.error ?: getString(R.string.update_err_install))
            return
        }
        // PackageInstaller owns the session from here; UpdateInstallReceiver
        // reports the final status. Keep phase INSTALLING until then.
        finishForeground()
        stopSelf()
    }

    private suspend fun runRootInstall() {
        val path = state.value.apkPath
        if (path.isNullOrBlank() || !File(path).isFile) {
            finishInstallFailure(getString(R.string.update_err_apk_missing))
            return
        }
        pendingInstallAfterPermission = false
        state.update {
            it.copy(
                phase = Phase.INSTALLING,
                percent = 100,
                kind = null,
                message = getString(R.string.update_installing_root),
                installingViaRoot = true
            )
        }
        updateProgress(getString(R.string.update_installing_root), 0, true, showCancel = false)
        val result = UpdateInstaller.installViaRoot(path)
        if (cancelRequested) return
        if (result.success) {
            Log.i(TAG, "Root install succeeded")
            UpdateInstaller.cleanup(this, path)
            pendingInstallAfterPermission = false
            state.value = State()
            cancelNotifications(this)
            finishForeground()
            stopSelf()
        } else {
            val error = result.error?.trim().orEmpty()
            val message = if (error.isEmpty()) {
                getString(R.string.update_err_root)
            } else {
                getString(R.string.update_err_root_detail, error)
            }
            finishInstallFailure(message, FailureKind.ROOT_INSTALL)
        }
    }

    private fun finishInstallFailure(message: String, kind: FailureKind = FailureKind.INSTALL) {
        publishInstallFailure(this, message, kind)
        finishForeground()
        stopSelf()
    }

    private fun finishForeground() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }

    /** Publishes a terminal download failure and drops the foreground notification. */
    private fun fail(kind: FailureKind, url: String, dest: File) {
        if (cancelRequested) return
        runCatching { dest.delete() }.ignore()
        pendingInstallAfterPermission = false
        state.update {
            it.copy(
                phase = Phase.FAILED,
                percent = 0,
                kind = kind,
                sourceUrl = url,
                message = messageFor(kind),
                apkPath = null,
                installingViaRoot = false
            )
        }
        NotificationManagerCompat.from(this).cancel(NOTIF_ID)
        finishForeground()
        stopSelf()
    }

    private fun messageFor(kind: FailureKind): String = when (kind) {
        FailureKind.TIMEOUT     -> getString(R.string.update_err_timeout)
        FailureKind.NOT_FOUND   -> getString(R.string.setting_update_err_not_found)
        FailureKind.PERMISSION  -> getString(R.string.update_err_permission)
        FailureKind.INSTALL     -> getString(R.string.update_err_install)
        FailureKind.ROOT_INSTALL -> getString(R.string.update_err_root)
        FailureKind.HTTP        -> getString(R.string.update_err_download)
        FailureKind.NETWORK     -> getString(R.string.update_err_download)
    }

    /** @return null on success, or the reason the transfer was abandoned. */
    private fun download(url: String, dest: File): FailureKind? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                // Per-read timeout: only catches a fully stalled socket.
                readTimeout = CONNECT_TIMEOUT_MS
                setRequestProperty("Accept", "application/octet-stream")
            }
            val code = conn.responseCode
            if (code != 200) {
                Log.w(TAG, "HTTP $code for $url")
                return if (code == 404 || code == 410) FailureKind.NOT_FOUND
                       else FailureKind.HTTP
            }

            val total = conn.contentLengthLong.takeIf { it > 0L }
            var written = 0L
            var lastPercent = -1
            val startedAt = System.currentTimeMillis()
            // Watch the *displayed* progress, not raw byte arrival: a mirror
            // that trickles a few bytes at a time keeps the socket alive but
            // leaves the bar frozen, which is exactly what the user sees.
            var lastProgressAt = startedAt

            conn.inputStream.use { input ->
                dest.outputStream().use { out ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        // The cancel signal can arrive while we are blocked in
                        // input.read() on a previous iteration. Recheck before
                        // every read so a cancelled transfer stops at the next
                        // chunk instead of finishing and being installed.
                        if (cancelRequested) {
                            Log.i(TAG, "Download cancelled mid-transfer")
                            runCatching { dest.delete() }.ignore()
                            break
                        }
                        val now = System.currentTimeMillis()
                        if (now - lastProgressAt > STALL_TIMEOUT_MS) {
                            Log.e(
                                TAG,
                                "Progress stalled: ${now - lastProgressAt}ms since ${lastPercent}% " +
                                    "($written bytes)"
                            )
                            runCatching { dest.delete() }.ignore()
                            return FailureKind.TIMEOUT
                        }
                        if (now - startedAt > TOTAL_TIMEOUT_MS) {
                            Log.e(TAG, "Overall timeout after ${TOTAL_TIMEOUT_MS}ms")
                            runCatching { dest.delete() }.ignore()
                            return FailureKind.TIMEOUT
                        }

                        val n = input.read(buffer)
                        if (n <= 0) break
                        val arrivedAt = System.currentTimeMillis()
                        out.write(buffer, 0, n)
                        written += n

                        // The watchdog watches bytes arriving, not the displayed
                        // percentage: a slow link can spend 30 s inside one
                        // percent of a 100 MB APK without ever stalling.
                        lastProgressAt = arrivedAt
                        val percent = total?.let { ((written * 100) / it).toInt() } ?: -1
                        if (percent != lastPercent) {
                            lastPercent = percent
                            updateProgress(
                                getString(R.string.update_downloading, percent),
                                percent,
                                false,
                                showCancel = true
                            )
                            if (!cancelRequested) {
                                state.update { it.copy(phase = Phase.DOWNLOADING, percent = percent) }
                            }
                        }
                    }
                }
            }

            if (total != null && written != total) {
                Log.e(TAG, "Truncated: $written of $total bytes")
                runCatching { dest.delete() }.ignore()
                return FailureKind.TIMEOUT
            }
            Log.i(TAG, "Downloaded $written bytes to ${dest.name}")
            null
        } catch (e: Exception) {
            Log.e(TAG, "Download error: ${e.javaClass.simpleName}: ${e.message}")
            runCatching { dest.delete() }.ignore()
            FailureKind.NETWORK
        } finally {
            conn?.disconnect()
        }
    }

    private fun startForegroundCompat(text: String, showCancel: Boolean) {
        // A foreground service notification cannot be posted to a channel that
        // does not exist yet; create it before startForeground on a fresh
        // install (previously only the failure path created the channel).
        ensureChannel(this)
        val notification = buildNotification(text, 0, true, showCancel)
        ServiceCompat.startForeground(
            this,
            NOTIF_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
    }

    private fun updateProgress(
        text: String,
        percent: Int,
        indeterminate: Boolean,
        showCancel: Boolean = true
    ) {
        if (cancelRequested) return
        val nm = NotificationManagerCompat.from(this)
        runCatching {
            nm.notify(NOTIF_ID, buildNotification(text, percent, indeterminate, showCancel))
        }.ignore()
    }

    private fun buildNotification(
        text: String,
        percent: Int,
        indeterminate: Boolean,
        showCancel: Boolean
    ) = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher_round)
        .setContentTitle(getString(R.string.update_title))
        .setContentText(text)
        .setProgress(100, percent, indeterminate)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        .setContentIntent(
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        .apply {
            if (showCancel) {
                addAction(
                    0,
                    getString(R.string.update_cancel),
                    PendingIntent.getService(
                        this@UpdateDownloadService,
                        1,
                        Intent(this@UpdateDownloadService, UpdateDownloadService::class.java)
                            .setAction(ACTION_CANCEL),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }
        }
        .build()

    override fun onDestroy() {
        job?.cancel()
        scope.cancel()
        super.onDestroy()
    }
}
