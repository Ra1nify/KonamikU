package org.cf0x.konamiku.ui.components

import android.content.ClipData
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.textfield.TextField as CouiTextField
import com.itos.coui.theme.CouiTheme
import top.yukonga.miuix.kmp.basic.SmallTitle as MiuixSmallTitle
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import org.cf0x.konamiku.ui.theme.MonospaceNumericStyle

data class ConverterField(
    val label: String,
    val placeholder: String,
    val keyboardType: KeyboardType = KeyboardType.Ascii,
    val capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    val maxLength: Int = Int.MAX_VALUE,
    val filter: (String) -> String = { it },
    val validate: (String) -> Boolean
)

sealed class ConvertResult {
    data class Success(val value: String) : ConvertResult()
    data class Warning(val value: String, val note: String) : ConvertResult()
    data class Failure(val reason: String) : ConvertResult()
    object Skip : ConvertResult()
}

@Composable
fun ReorderableConverter(
    fields: List<ConverterField>,
    onConvert: (sourceIndex: Int, value: String) -> List<ConvertResult>,
    modifier: Modifier = Modifier
) {
    require(fields.isNotEmpty())

    var displayOrder by remember { mutableStateOf(fields.indices.toList()) }
    val values = remember { mutableStateListOf(*Array(fields.size) { "" }) }
    val errors = remember { mutableStateListOf<String?>(*arrayOfNulls(fields.size)) }
    val resultNotes = remember { mutableStateListOf<String?>(*arrayOfNulls(fields.size)) }
    val isResult = remember { mutableStateListOf(*Array(fields.size) { false }) }
    val focusRequester = remember { FocusRequester() }
    var focusPending by remember { mutableStateOf(false) }

    val sourceIdx = displayOrder[0]
    val canConvert = fields[sourceIdx].validate(values[sourceIdx])
    val motion = AppTokens.motion

    fun clearResults() {
        for (i in isResult.indices) isResult[i] = false
        for (i in errors.indices) errors[i] = null
        for (i in resultNotes.indices) resultNotes[i] = null
    }

    fun activateField(fieldIndex: Int) {
        if (fieldIndex == displayOrder[0]) return
        displayOrder = listOf(fieldIndex) + displayOrder.filter { it != fieldIndex }
        focusPending = true
        clearResults()
    }

    fun doConvert() {
        val src = displayOrder[0]
        val results = onConvert(src, values[src])
        results.forEachIndexed { idx, result ->
            when (result) {
                is ConvertResult.Success -> {
                    values[idx] = result.value
                    errors[idx] = null
                    resultNotes[idx] = null
                    isResult[idx] = true
                }
                is ConvertResult.Warning -> {
                    values[idx] = result.value
                    errors[idx] = null
                    resultNotes[idx] = result.note
                    isResult[idx] = true
                }
                is ConvertResult.Failure -> {
                    values[idx] = ""
                    errors[idx] = result.reason
                    resultNotes[idx] = null
                    isResult[idx] = false
                }
                ConvertResult.Skip -> Unit
            }
        }
    }

    LaunchedEffect(displayOrder) {
        if (focusPending) {
            delay(80)
            runCatching { focusRequester.requestFocus() }
            focusPending = false
        }
    }

    if (LocalDesignSystem.current == DesignSystem.MIUIX) {
        val clipboard = LocalClipboard.current
        val scope = rememberCoroutineScope()

        Column(modifier = modifier.fillMaxWidth()) {
            MiuixSmallTitle(
                text = stringResource(R.string.tools_id_converter_title),
                insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 28.dp, vertical = 8.dp)
            )

            DsSegmentedControl(
                items = fields.map { it.label },
                selectedIndex = sourceIdx,
                onSelectionChanged = { activateField(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            )

            Spacer(Modifier.height(10.dp))

            val currentFields by rememberUpdatedState(fields)
            val sourceState = remember(sourceIdx) { TextFieldState(values[sourceIdx]) }
            val sourceFilter = remember(sourceIdx) {
                InputTransformation {
                    val proposed = asCharSequence().toString()
                    val filtered = currentFields[sourceIdx].filter(proposed)
                    if (filtered != proposed) {
                        val cursor = selection.end
                        replace(0, length, filtered)
                        placeCursorBeforeCharAt(cursor.coerceAtMost(length))
                    }
                }
            }
            LaunchedEffect(sourceState) {
                snapshotFlow { sourceState.text.toString() }.collect { text ->
                    if (text != values[sourceIdx]) {
                        values[sourceIdx] = text
                        clearResults()
                    }
                }
            }
            MiuixTextField(
                state = sourceState,
                label = fields[sourceIdx].placeholder,
                useLabelAsPlaceholder = true,
                inputTransformation = sourceFilter,
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = MiuixTheme.textStyles.body1.merge(MonospaceNumericStyle),
                keyboardOptions = KeyboardOptions(
                    keyboardType = fields[sourceIdx].keyboardType,
                    capitalization = fields[sourceIdx].capitalization,
                    imeAction = ImeAction.Done
                ),
                onKeyboardAction = { if (canConvert) doConvert() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            )

            Spacer(Modifier.height(10.dp))

            DsButton(
                text = stringResource(R.string.tools_convert),
                onClick = ::doConvert,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                enabled = canConvert,
                style = DsButtonStyle.Primary
            )

            Spacer(Modifier.height(10.dp))

            AnimatedContent(
                targetState = displayOrder,
                transitionSpec = { fadeIn(motion.fast()) togetherWith fadeOut(motion.fast()) },
                label = "miuix_converter_reorder"
            ) { order ->
                val targets = order.drop(1)
                DsGroup {
                    targets.forEachIndexed { listIdx, idx ->
                        var copied by remember(idx, values[idx]) { mutableStateOf(false) }
                        val hasResult = isResult[idx] && values[idx].isNotEmpty()
                        val summaryText = when {
                            errors[idx] != null -> errors[idx]
                            values[idx].isNotEmpty() && resultNotes[idx] != null ->
                                "${values[idx]} (${resultNotes[idx]})"
                            values[idx].isNotEmpty() -> values[idx]
                            else -> "—"
                        }
                        DsItem(
                            title = fields[idx].label,
                            summary = summaryText,
                            trailing = if (hasResult) {
                                {
                                    Icon(
                                        imageVector = if (copied) DsIcons.check() else DsIcons.copy(),
                                        contentDescription = stringResource(R.string.action_copy),
                                        tint = MiuixTheme.colorScheme.primary
                                    )
                                }
                            } else null,
                            onClick = {
                                if (hasResult) {
                                    scope.launch {
                                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("", values[idx])))
                                        copied = true
                                        delay(1600)
                                        copied = false
                                    }
                                } else {
                                    activateField(idx)
                                }
                            }
                        )
                        if (listIdx < targets.lastIndex) {
                            DsDivider()
                        }
                    }
                }
            }
        }
        return
    }

    if (LocalDesignSystem.current == DesignSystem.COUI) {
        val clipboard = LocalClipboard.current
        val scope = rememberCoroutineScope()

        Column(modifier = modifier.fillMaxWidth()) {
            // 1. Title (matches CouiGroup native GroupTitle margin/spacing)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = CouiPageDefaults.categoryTopSpacing)
                    .padding(horizontal = 32.dp, vertical = 8.dp)
                    .heightIn(min = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CouiText(
                    text = stringResource(R.string.tools_id_converter_title),
                    kind = CouiTextKind.GroupTitle,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.semantics { heading() }
                )
            }

            // 2. Sliding segmented selector
            DsSegmentedControl(
                items = fields.map { it.label },
                selectedIndex = sourceIdx,
                onSelectionChanged = { activateField(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiPageDefaults.horizontalMargin)
            )

            Spacer(Modifier.height(10.dp))

            // 3. Input field card (tightly grouped with selector)
            Column(
                modifier = Modifier
                    .padding(horizontal = CouiPageDefaults.horizontalMargin)
                    .fillMaxWidth()
                    .couiCardLayer()
                    .clip(CouiPageDefaults.shape)
                    .background(CouiTheme.colorScheme.card)
            ) {
                CouiTextField(
                    modifier = Modifier.padding(vertical = 2.dp),
                    value = values[sourceIdx],
                    onValueChange = { v ->
                        values[sourceIdx] = fields[sourceIdx].filter(v)
                        clearResults()
                    },
                    title = fields[sourceIdx].label,
                    placeholder = fields[sourceIdx].placeholder,
                    textStyle = MonospaceNumericStyle,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = fields[sourceIdx].keyboardType,
                        capitalization = fields[sourceIdx].capitalization,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { if (canConvert) doConvert() }
                    )
                )
            }

            Spacer(Modifier.height(10.dp))

            // 4. Convert button
            DsButton(
                text = stringResource(R.string.tools_convert),
                onClick = ::doConvert,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiPageDefaults.horizontalMargin),
                enabled = canConvert,
                style = DsButtonStyle.Primary
            )

            Spacer(Modifier.height(10.dp))

            // 5. Results card (tightly grouped with Convert button)
            AnimatedContent(
                targetState = displayOrder,
                transitionSpec = { fadeIn(motion.fast()) togetherWith fadeOut(motion.fast()) },
                label = "coui_converter_reorder"
            ) { order ->
                val targets = order.drop(1)
                Column(
                    modifier = Modifier
                        .padding(horizontal = CouiPageDefaults.horizontalMargin)
                        .fillMaxWidth()
                        .couiCardLayer()
                        .clip(CouiPageDefaults.shape)
                        .background(CouiTheme.colorScheme.card)
                ) {
                    targets.forEachIndexed { listIdx, idx ->
                        var copied by remember(idx, values[idx]) { mutableStateOf(false) }
                        val hasResult = isResult[idx] && values[idx].isNotEmpty()
                        val summaryText = when {
                            errors[idx] != null -> errors[idx]
                            values[idx].isNotEmpty() && resultNotes[idx] != null ->
                                "${values[idx]} (${resultNotes[idx]})"
                            values[idx].isNotEmpty() -> values[idx]
                            else -> "—"
                        }
                        val pos = when {
                            targets.size <= 1 -> DsItemPosition.Single
                            listIdx == 0 -> DsItemPosition.First
                            listIdx == targets.lastIndex -> DsItemPosition.Last
                            else -> DsItemPosition.Middle
                        }
                        CompositionLocalProvider(LocalDsItemPosition provides pos) {
                            DsItem(
                                title = fields[idx].label,
                                summary = summaryText,
                                trailing = if (hasResult) {
                                    {
                                        Icon(
                                            imageVector = if (copied) DsIcons.check() else DsIcons.copy(),
                                            contentDescription = stringResource(R.string.action_copy),
                                            tint = CouiTheme.colorScheme.accent
                                        )
                                    }
                                } else null,
                                onClick = {
                                    if (hasResult) {
                                        scope.launch {
                                            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("", values[idx])))
                                            copied = true
                                            delay(1600)
                                            copied = false
                                        }
                                    } else {
                                        activateField(idx)
                                    }
                                }
                            )
                        }
                        if (listIdx < targets.lastIndex) {
                            DsDivider()
                        }
                    }
                }
            }
        }
        return
    }

    Column(modifier = modifier) {
        AnimatedContent(
            targetState = displayOrder,
            transitionSpec = {
                fadeIn(motion.fast()) togetherWith fadeOut(motion.fast())
            },
            label = "converter_reorder"
        ) { order ->
            Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)) {
                val src = order[0]

                FieldItem(
                    field = fields[src],
                    value = values[src],
                    onValueChange = { v ->
                        values[src] = fields[src].filter(v)
                        clearResults()
                    },
                    error = errors[src],
                    resultNote = null,
                    isResult = false,
                    isSource = true,
                    onActivate = null,
                    focusRequester = focusRequester
                )

                DsButton(
                    text = stringResource(R.string.tools_convert),
                    onClick = ::doConvert,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    enabled = canConvert,
                    style = DsButtonStyle.Primary,
                    icon = DsIcons.swap()
                )

                order.drop(1).forEach { idx ->
                    FieldItem(
                        field = fields[idx],
                        value = values[idx],
                        onValueChange = { v ->
                            values[idx] = fields[idx].filter(v)
                            isResult[idx] = false
                            errors[idx] = null
                            resultNotes[idx] = null
                        },
                        error = errors[idx],
                        resultNote = resultNotes[idx],
                        isResult = isResult[idx],
                        isSource = false,
                        onActivate = { activateField(idx) },
                        focusRequester = null
                    )
                }
            }
        }
    }
}

@Composable
private fun FieldItem(
    field: ConverterField,
    value: String,
    onValueChange: (String) -> Unit,
    error: String?,
    resultNote: String?,
    isResult: Boolean,
    isSource: Boolean,
    onActivate: (() -> Unit)?,
    focusRequester: FocusRequester?
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }

    val containerColor = if (isResult) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }

    val supportingText: (@Composable () -> Unit)? = when {
        error != null -> {
            { Text(error, color = MaterialTheme.colorScheme.error) }
        }
        resultNote != null -> {
            { Text(resultNote, color = MaterialTheme.colorScheme.tertiary) }
        }
        isSource -> {
            {
                Text(
                    text = "${value.length}${if (field.maxLength != Int.MAX_VALUE) " / ${field.maxLength}" else ""}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        else -> null
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        readOnly = !isSource,
        label = { Text(field.label) },
        shape = AppTokens.shapes.control,
        placeholder = {
            Text(
                text = field.placeholder,
                style = MaterialTheme.typography.bodyMedium
                    .merge(MonospaceNumericStyle)
                    .copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
            )
        },
        singleLine = true,
        isError = error != null,
        supportingText = supportingText,
        trailingIcon = if (isResult && value.isNotEmpty()) {
            {
                IconButton(
                    onClick = {
                        scope.launch {
                            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("", value)))
                            copied = true
                            delay(1600)
                            copied = false
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (copied) DsIcons.check() else DsIcons.copy(),
                        contentDescription = stringResource(R.string.action_copy),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else null,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = containerColor,
            focusedContainerColor = containerColor,
            disabledContainerColor = containerColor,
            unfocusedBorderColor = if (isSource) MaterialTheme.colorScheme.outlineVariant else Color.Transparent,
            focusedBorderColor = MaterialTheme.colorScheme.primary
        ),
        textStyle = MaterialTheme.typography.bodyLarge.merge(MonospaceNumericStyle),
        keyboardOptions = KeyboardOptions(
            keyboardType = field.keyboardType,
            capitalization = field.capitalization
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
            .onFocusChanged { fs ->
                if (fs.isFocused && onActivate != null) onActivate()
            }
    )
}
