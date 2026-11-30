package org.cf0x.konamiku.system

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import org.cf0x.konamiku.util.KonamikuLog as Log
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.flow.first
import org.cf0x.konamiku.MainActivity
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.UpdateInterval
import org.cf0x.konamiku.data.UpdateMode
import org.cf0x.konamiku.data.UpdateState
import java.util.concurrent.TimeUnit

/**
 * Unified entry point for update checks.
 *
 * Both manual ("Check Now") and automatic (WorkManager) checks go through
 * [performCheck], which reads the stored URL configuration and interval from
 * DataStore, resolves the effective URL, executes the HTTP check, persists
 * the last-check timestamp, and optionally posts a notification.
 *
 * Scheduling is handled by [schedule] / [cancel], which manage a WorkManager
 * periodic job that triggers [performCheck] at the configured interval.
 */
object UpdateManager {

    private const val TAG = "KonamikU-UpdateMgr"
    private const val UNIQUE_WORK_NAME = "konamiku_update_check"
    private const val SCHEDULE_PREFS = "konamiku_update_schedule"
    private const val KEY_SCHEDULED_INTERVAL = "interval"
    const val NOTIF_ID_UPDATE = 2001

    /** Repo that hosts update.json on the `info` branch (fallback when unset). */
    private const val DEFAULT_UPDATE_URL =
        "https://raw.githubusercontent.com/Ra1nify/KonamikU/info/update.json"

    /** Default gh-proxy prefix, used when [AppDataStore.updateMirrorBase] is blank. */
    private const val DEFAULT_MIRROR_PREFIX = "https://gh-proxy.com/"

    /**
     * Resolved update endpoints shared by the actual check and by the
     * settings-screen latency tester, so both always agree.
     */
    data class UpdateEndpoints(
        /** Full URL of update.json without any proxy applied. */
        val githubUrl: String,
        /** Prefix prepended when [mode] is [UpdateMode.PROXY] (may be blank). */
        val mirrorPrefix: String,
        /** Fully independent URL; when non-blank it wins over everything. */
        val customUrl: String,
        val mode: UpdateMode
    ) {
        /** The URL that will actually be requested for update.json. */
        val effectiveUrl: String
            get() = when {
                customUrl.isNotBlank() -> customUrl
                mode == UpdateMode.PROXY && mirrorPrefix.isNotBlank() ->
                    "${mirrorPrefix.trimEnd('/')}/${githubUrl.trimStart('/')}"
                else -> githubUrl
            }

        /** Prefix that must be applied to absolute changelog URLs, or "" for none. */
        val changelogMirrorPrefix: String
            get() = if (customUrl.isBlank() && mode == UpdateMode.PROXY) mirrorPrefix else ""

        /**
         * The URL a download should start from, given the manifest's
         * `download_url`.
         *
         * Mirrors are applied on the client (the manifest stays minimal), but
         * a custom URL means the user runs their own server, so we never
         * wrap it.
         */
        fun resolveDownloadUrl(downloadUrl: String): String {
            val direct = downloadUrl.trim()
            if (direct.isBlank()) return direct
            val prefix = changelogMirrorPrefix
            return if (prefix.isBlank()) direct
                   else "${prefix.trimEnd('/')}/${direct.trimStart('/')}"
        }

        /** The unmirrored URL, used as a one-shot fallback when the mirror fails. */
        fun directDownloadUrl(downloadUrl: String): String = downloadUrl.trim()
    }

    /**
     * Reads the update configuration from DataStore and resolves endpoints.
     *
     * [UpdateMode] is the authority here: GITHUB never touches the mirror,
     * PROXY always prepends it, and a non-blank [customUrl] overrides both.
     */
    suspend fun resolveEndpoints(dataStore: AppDataStore): UpdateEndpoints {
        val githubUrl = runCatching { dataStore.updateGithubBase.first() }
            .getOrDefault("").ifBlank { DEFAULT_UPDATE_URL }
        val mirrorPrefix = runCatching { dataStore.updateMirrorBase.first() }
            .getOrDefault("").ifBlank { DEFAULT_MIRROR_PREFIX }
        val customUrl = runCatching { dataStore.updateCustomBase.first() }
            .getOrDefault("")
        val mode = runCatching { dataStore.updateMode.first() }
            .getOrDefault(UpdateMode.GITHUB)

        return UpdateEndpoints(
            githubUrl = githubUrl,
            mirrorPrefix = mirrorPrefix,
            customUrl = customUrl,
            mode = mode
        )
    }

    // ── Scheduling ────────────────────────────────────────────────────────

    /**
     * Schedule periodic auto-update checks via WorkManager.
     * Pass [UpdateInterval.OFF] to cancel any existing schedule.
     *
     * WorkManager's UPDATE policy resets the pending delay, so rescheduling on
     * every app start used to postpone the check indefinitely. KEEP alone would
     * ignore a real interval change from Settings. Track the last scheduled
     * interval synchronously and replace the work only when it actually changed.
     */
    fun schedule(context: Context, interval: UpdateInterval) {
        val wm = WorkManager.getInstance(context)
        val prefs = context.getSharedPreferences(SCHEDULE_PREFS, Context.MODE_PRIVATE)
        if (interval == UpdateInterval.OFF) {
            Log.i(TAG, "Update check disabled — cancelling periodic work")
            wm.cancelUniqueWork(UNIQUE_WORK_NAME)
            prefs.edit().remove(KEY_SCHEDULED_INTERVAL).apply()
            return
        }

        val intervalChanged = prefs.getString(KEY_SCHEDULED_INTERVAL, null) != interval.name

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(
            interval.millis, TimeUnit.MILLISECONDS
        )
            .setConstraints(constraints)
            .build()

        wm.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            if (intervalChanged) ExistingPeriodicWorkPolicy.UPDATE
            else ExistingPeriodicWorkPolicy.KEEP,
            request
        )
        prefs.edit().putString(KEY_SCHEDULED_INTERVAL, interval.name).apply()
        Log.i(TAG, "Scheduled update check every ${interval.millis}ms (${interval.name}), " +
                "replaced=$intervalChanged")
    }

    /** Cancel any scheduled periodic update check. */
    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    // ── Unified check ------------------------------------------------------

    /**
     * Run a full update check using the configuration stored in [dataStore].
     *
     * @param showNotification  when true (auto mode), a system notification is
     *                          posted if an update is found. The caller
     *                          (e.g. SettingScreen) should pass `false` and
     *                          handle the returned [UpdateState] itself.
     * @return [UpdateState] describing the result (callers inspect `.hasUpdate`,
     *         `.error`, `.changelog`, etc.)
     */
    suspend fun performCheck(
        context: Context,
        dataStore: AppDataStore,
        showNotification: Boolean = true,
        /**
         * When true, the interval-is-OFF guard and the 80%% elapsed guard
         * are bypassed — used for manual "Check Now" so the user can always
         * trigger a check regardless of the interval setting.
         */
        force: Boolean = false
    ): UpdateState {
        // 1. Read configuration
        val interval = runCatching { dataStore.updateInterval.first() }
            .getOrDefault(UpdateInterval.OFF)

        if (!force && interval == UpdateInterval.OFF) {
            Log.d(TAG, "Interval is OFF, skipping check")
            return UpdateState()
        }

        if (!force) {
            val lastCheck = runCatching { dataStore.updateLastCheck.first() }.getOrDefault(0L)
            val elapsed = System.currentTimeMillis() - lastCheck
            if (elapsed < interval.millis * 0.8) {
                Log.d(TAG, "Skipping — only ${elapsed}ms since last check (interval=${interval.millis}ms)")
                return UpdateState()
            }
        }

        // 2. Resolve URLs — UpdateMode decides whether the mirror is used
        val endpoints = resolveEndpoints(dataStore)

        // 3. Execute HTTP check
        Log.i(TAG, "Running update check… mode=${endpoints.mode} url=${endpoints.effectiveUrl}")
        val state = UpdateChecker.check(
            githubUrl = endpoints.githubUrl,
            mirrorPrefix = endpoints.changelogMirrorPrefix,
            customUrl = endpoints.customUrl
        )

        // 4. Persist timestamp & notify
        if (state.hasUpdate) {
            Log.i(TAG, "Update found: ${state.latestVersion}")
            if (showNotification) {
                showUpdateNotification(context, state.latestVersion ?: "")
            }
            dataStore.saveUpdateLastCheck(System.currentTimeMillis())
        } else if (state.errorKind != null || state.error != null) {
            Log.w(TAG, "Update check error: kind=${state.errorKind} detail=${state.error}")
        } else {
            Log.i(TAG, "No update available")
            dataStore.saveUpdateLastCheck(System.currentTimeMillis())
        }

        return state
    }

    // ── Notification helper (used by both auto and test flows) ────────────

    fun showUpdateNotification(context: Context, version: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, "konamiku_live_important")
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(context.getString(R.string.setting_update_new_title))
            .setContentText(context.getString(R.string.setting_update_new_msg, version))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val nm = context.getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_ID_UPDATE, notification)
    }
}
