package org.cf0x.konamiku.system

import org.cf0x.konamiku.util.KonamikuLog as Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.UpdateFailure

/**
 * WorkManager worker that delegates to [UpdateManager.performCheck].
 *
 * Scheduling is managed by [UpdateManager.schedule] / [UpdateManager.cancel];
 * this class exists only because WorkManager requires a concrete Worker class.
 */
class UpdateCheckWorker(
    appContext: android.content.Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        private const val TAG = "UpdateCheckWorker"
    }

    override suspend fun doWork(): Result {
        Log.i(TAG, "Worker triggered — delegating to UpdateManager")
        val dataStore = AppDataStore(applicationContext)
        return try {
            val state = UpdateManager.performCheck(
                context = applicationContext,
                dataStore = dataStore,
                showNotification = true
            )
            when (state.errorKind) {
                null -> Result.success()
                // Transient: the mirror may come back or stop rate-limiting.
                UpdateFailure.NETWORK, UpdateFailure.BLOCKED, UpdateFailure.HTTP -> {
                    Log.w(TAG, "Transient check failure, retrying: ${state.errorKind}")
                    Result.retry()
                }
                // Permanent: retrying a broken URL or malformed update.json
                // just burns battery and data on every scheduled run.
                else -> {
                    Log.w(TAG, "Permanent check failure: ${state.errorKind}")
                    Result.failure()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Check failed: ${e.message}")
            Result.retry()
        }
    }
}
