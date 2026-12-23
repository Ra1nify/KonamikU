package org.cf0x.konamiku.system

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.UserHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.cf0x.konamiku.util.KonamikuLog as Log
import org.cf0x.konamiku.util.ignore
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Hands a downloaded APK to [PackageInstaller] for an in-app install, or to
 * `pm install` when the user explicitly asks for a root install.
 *
 * We use a [PackageInstaller.Session] (streaming write + commit) rather than
 * `ACTION_VIEW` on a file:// URI: the latter dumps the user into a browser or
 * a file manager and loses the changelog context entirely.
 *
 * The commit result is delivered to [UpdateInstallReceiver] through a
 * broadcast PendingIntent — a session commit outlives this process, so it
 * cannot be awaited inline.
 */
object UpdateInstaller {

    const val TAG = "KonamikU-Installer"

    /** Broadcast action that [UpdateInstallReceiver] listens for. */
    const val ACTION_INSTALL_RESULT = "org.cf0x.konamiku.ACTION_INSTALL_RESULT"

    private const val ROOT_INSTALL_TIMEOUT_SECONDS = 120L

    data class InstallResult(
        val committed: Boolean,
        val error: String? = null
    )

    data class RootInstallResult(
        val success: Boolean,
        val error: String? = null
    )

    /**
     * Whether the user has granted this app permission to install packages.
     * Always true below API 26, where the permission is not per-app.
     */
    fun canInstall(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    /** Opens the system screen where the user can allow installs from this app. */
    fun requestInstallPermission(context: Context) {
        val intent = Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
            .setData(Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure { Log.w(TAG, "Cannot open unknown-sources settings: ${it.message}") }
    }

    /**
     * Installs [apk] from absolute [path].
     *
     * @return committed=true when the session was committed (the result arrives
     *         later through [UpdateInstallReceiver]); committed=false with a
     *         diagnostic message when the session could not be created or written.
     */
    fun install(context: Context, path: String): InstallResult {
        val apk = File(path)
        if (!apk.isFile || apk.length() <= 0L) {
            Log.e(TAG, "APK missing or empty: $path")
            return InstallResult(false, "APK missing or empty")
        }

        var session: PackageInstaller.Session? = null
        return try {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL
            ).apply {
                // PackageInstaller rejects sessions without a size hint on some
                // OEM builds; the APK length is the exact payload size.
                setSize(apk.length())
                setAppPackageName(context.packageName)
            }

            val sessionId = installer.createSession(params)
            session = installer.openSession(sessionId)

            session.openWrite("base.apk", 0L, apk.length()).use { out ->
                apk.inputStream().use { input -> input.copyTo(out, DEFAULT_BUFFER_SIZE) }
                session.fsync(out)
            }

            val resultIntent = Intent(context, UpdateInstallReceiver::class.java).apply {
                action = ACTION_INSTALL_RESULT
            }
            // The platform writes EXTRA_STATUS / EXTRA_STATUS_MESSAGE into this
            // intent, so it must be mutable. On API 35+ an immutable
            // PendingIntent makes Session.commit() throw IllegalArgumentException.
            val pending = PendingIntent.getBroadcast(
                context,
                sessionId,
                resultIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )

            session.commit(pending.intentSender)
            Log.i(TAG, "Session $sessionId committed for $path")
            InstallResult(true)
        } catch (e: Exception) {
            Log.e(TAG, "Install failed: ${e.javaClass.simpleName}: ${e.message}")
            runCatching { session?.abandon() }.ignore()
            InstallResult(false, e.message ?: e.javaClass.simpleName)
        } finally {
            runCatching { session?.close() }.ignore()
        }
    }

    /**
     * Installs [path] as root via `su -c pm install -r`.
     *
     * This intentionally never uninstalls the existing package: a signature
     * mismatch fails here just like it does through PackageInstaller, and
     * wiping app data automatically would be destructive.
     */
    suspend fun installViaRoot(path: String): RootInstallResult = withContext(Dispatchers.IO) {
        val apk = File(path)
        if (!apk.isFile || apk.length() <= 0L) {
            Log.e(TAG, "APK missing or empty for root install: $path")
            return@withContext RootInstallResult(false, "APK missing or empty")
        }

        // Quote the path for the root shell even though our cache file name is
        // fixed — the value is still interpolated into a shell command.
        val quotedPath = "'" + apk.absolutePath.replace("'", "'\\''") + "'"
        val command = "pm install -r --user ${UserHandle.myUserId()} $quotedPath"
        var proc: Process? = null
        try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            proc = process
            val output = StringBuilder()
            val reader = Thread {
                runCatching {
                    process.inputStream.bufferedReader().use { output.append(it.readText()) }
                }.ignore()
            }.apply {
                isDaemon = true
                start()
            }

            val finished = process.waitFor(ROOT_INSTALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                Log.e(TAG, "Root install timed out after ${ROOT_INSTALL_TIMEOUT_SECONDS}s")
                return@withContext RootInstallResult(false, "Root install timed out")
            }
            reader.join(1500)
            val exit = process.exitValue()
            val text = output.toString().trim()
            val ok = exit == 0 && text.contains("Success", ignoreCase = true)
            if (ok) {
                Log.i(TAG, "Root install succeeded for $path")
                RootInstallResult(true)
            } else {
                val detail = text.lineSequence()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
                    .take(300)
                    .ifBlank { "pm install failed (exit=$exit)" }
                Log.e(TAG, "Root install failed (exit=$exit): $detail")
                RootInstallResult(false, detail)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Root install error: ${e.javaClass.simpleName}: ${e.message}")
            RootInstallResult(false, e.message ?: e.javaClass.simpleName)
        } finally {
            runCatching { proc?.destroy() }.ignore()
        }
    }

    /** Copies the downloaded APK into a user-chosen SAF document URI. */
    suspend fun saveToUri(context: Context, sourcePath: String, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val apk = File(sourcePath)
            if (!apk.isFile || apk.length() <= 0L) {
                Log.e(TAG, "APK missing or empty for SAF save: $sourcePath")
                return@withContext false
            }
            val out = context.contentResolver.openOutputStream(uri, "w")
                ?: return@withContext false
            out.use { output ->
                apk.inputStream().use { input -> input.copyTo(output, DEFAULT_BUFFER_SIZE) }
            }
            Log.i(TAG, "Saved APK to ${uri}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "SAF save failed: ${e.javaClass.simpleName}: ${e.message}")
            false
        }
    }

    /** Builds a filesystem-safe default name for the SAF create-document picker. */
    fun suggestedFileName(version: String?): String {
        val safe = version.orEmpty().trim().map { ch ->
            if (ch.isLetterOrDigit() || ch == '.' || ch == '-' || ch == '_') ch else '_'
        }.joinToString("").trim('_', '.', '-').removeSuffix(".apk").take(40)
        return "KonamikU-${safe.ifBlank { "update" }}.apk"
    }

    /** Deletes a previously downloaded APK once it is no longer needed. */
    fun cleanup(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
            .onFailure { Log.w(TAG, "Cannot delete $path: ${it.message}") }
    }
}
