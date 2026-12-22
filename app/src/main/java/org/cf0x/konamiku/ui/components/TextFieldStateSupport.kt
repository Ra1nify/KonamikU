package org.cf0x.konamiku.ui.components

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * Keeps a [TextFieldState] in sync with hoisted String state for the state-based
 * OutlinedTextField overload. [resetKey] recreates the buffer (e.g. when a dialog reopens).
 */
@Composable
internal fun rememberSyncedTextFieldState(
    value: String,
    onValueChange: (String) -> Unit,
    resetKey: Any? = Unit
): TextFieldState {
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val state = remember(resetKey) {
        TextFieldState(
            initialText = value,
            onTextChanged = { text ->
                val next = text.toString()
                if (next != currentValue) {
                    currentOnValueChange(next)
                }
            }
        )
    }
    LaunchedEffect(state, value) {
        if (state.text.toString() != value) {
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    return state
}

/**
 * Applies an input filter inside the field's own edit so rejected or rewritten text never
 * reaches the buffer.
 */
@Composable
internal fun rememberFilteringInputTransformation(
    transform: (String) -> String?
): InputTransformation {
    val currentTransform = rememberUpdatedState(transform)
    return remember { FilteringInputTransformation(currentTransform) }
}

private class FilteringInputTransformation(
    private val transform: State<(String) -> String?>
) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val proposed = asCharSequence().toString()
        when (val accepted = transform.value(proposed)) {
            null -> revertAllChanges()
            proposed -> Unit
            else -> {
                val cursor = selection.end
                replace(0, length, accepted)
                placeCursorBeforeCharAt(cursor.coerceAtMost(length))
            }
        }
    }
}
