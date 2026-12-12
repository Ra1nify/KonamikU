package org.cf0x.konamiku.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.cf0x.konamiku.R

/**
 * Last-resort prompt: the NFC service was restarted and this process still
 * cannot reach it after the binder caches were dropped.
 *
 * This should be rare now. The caches are cleared after a restart, which lets
 * the framework rebind in-process, and both call sites probe the proxy before
 * getting here. Seeing this dialog means that path did not work on the device.
 *
 * Deliberately not dismissable by tapping outside: the app cannot talk to the
 * NFC framework in this state, so leaving the dialog would strand the user on a
 * screen where nothing works. The button is the only way out.
 */
@Composable
fun RestartAppDialog(visible: Boolean, onConfirm: () -> Unit) {
    DsAlertDialog(
        visible = visible,
        onDismissRequest = {},
        title = stringResource(R.string.restart_app_dialog_title),
        message = stringResource(R.string.restart_app_dialog_msg),
        confirmText = stringResource(R.string.restart_app_dialog_confirm),
        onConfirm = onConfirm
    )
}
