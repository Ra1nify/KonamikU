package org.cf0x.konamiku.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.core.content.IntentCompat
import org.cf0x.konamiku.R
import org.cf0x.konamiku.util.KonamikuLog as Log

/**
 * Receives the [PackageInstaller] commit result.
 *
 * A successful install normally kills and restarts our process before this
 * broadcast is handled, so the success path is mostly a safety net; the
 * failure paths are what actually matter to the user.
 */
class UpdateInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE
        )
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                // The installer wants confirmation from the user. This should
                // not normally happen for a full install when
                // REQUEST_INSTALL_PACKAGES is granted, but some OEM builds
                // still raise it.
                val confirm = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                Log.i(UpdateInstaller.TAG, "Install needs user action")
                if (confirm == null) {
                    Log.e(UpdateInstaller.TAG, "Installer asked for confirmation but sent no intent")
                    UpdateDownloadService.publishInstallFailure(context, message)
                } else {
                    runCatching {
                        context.startActivity(
                            confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.onFailure { e ->
                        Log.e(UpdateInstaller.TAG, "Cannot launch confirm intent: ${e.message}")
                        // Without this the user sees nothing: the download
                        // service is already IDLE and no dialog/notification
                        // explains why the install did not proceed.
                        UpdateDownloadService.publishInstallFailure(context, message)
                    }
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                Log.i(UpdateInstaller.TAG, "Install succeeded")
                UpdateDownloadService.onInstallSucceeded(context)
            }

            else -> {
                Log.e(UpdateInstaller.TAG, "Install failed: status=$status msg=$message")
                UpdateDownloadService.publishInstallFailure(
                    context,
                    describeFailure(context, status, message)
                )
            }
        }
    }

    /**
     * Turns the PackageInstaller status code into an actionable message.
     * Signature conflicts in particular are not retryable: the installed app
     * must be uninstalled first, so refuse to hide the reason behind a
     * generic "rejected by the system" line.
     */
    private fun describeFailure(context: Context, status: Int, message: String?): String {
        val baseRes = when (status) {
            PackageInstaller.STATUS_FAILURE_BLOCKED -> R.string.update_err_install_blocked
            PackageInstaller.STATUS_FAILURE_ABORTED -> R.string.update_err_install_aborted
            PackageInstaller.STATUS_FAILURE_INVALID -> R.string.update_err_install_invalid
            PackageInstaller.STATUS_FAILURE_CONFLICT -> R.string.update_err_install_conflict
            PackageInstaller.STATUS_FAILURE_STORAGE -> R.string.update_err_install_storage
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> R.string.update_err_install_incompatible
            else -> R.string.update_err_install
        }
        val base = context.getString(baseRes)
        val detail = message?.trim()?.takeIf { it.isNotEmpty() }?.take(240)
        return if (detail == null) base else "$base ($detail)"
    }
}
