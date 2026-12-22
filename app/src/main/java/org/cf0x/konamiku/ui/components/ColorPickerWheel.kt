package org.cf0x.konamiku.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.itos.coui.layout.CouiPageDefaults
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import android.graphics.SweepGradient as AndroidSweepGradient

private enum class DragZone { NONE, RING, SQUARE }

@Composable
fun ColorPickerWheel(
    initialColor: Color = Color(0xFF6750A4),
    onColorChanged: (Color) -> Unit,
    modifier: Modifier = Modifier
) {
    val initHsv = remember(initialColor) {
        FloatArray(3).also {
            android.graphics.Color.colorToHSV(initialColor.toArgb(), it)
        }
    }

    var hue by remember { mutableFloatStateOf(initHsv[0]) }
    var sat by remember { mutableFloatStateOf(initHsv[1]) }
    var bri by remember { mutableFloatStateOf(initHsv[2]) }

    val currentColor by remember(hue, sat, bri) {
        derivedStateOf { Color.hsv(hue, sat, bri) }
    }

    val hueColors = remember {
        IntArray(361) { i ->
            android.graphics.Color.HSVToColor(floatArrayOf(i.toFloat(), 1f, 1f))
        }
    }

    var hexInput     by remember { mutableStateOf("") }
    var isEditingHex by remember { mutableStateOf(false) }
    var hexError     by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(currentColor) {
        onColorChanged(currentColor)
        if (!isEditingHex) {
            hexInput = "#%06X".format(currentColor.toArgb() and 0xFFFFFF)
        }
    }

    val isCoui = LocalDesignSystem.current == DesignSystem.COUI
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    // CouiBottomSheet does not scroll vertically, so bound wheel size statically to fit with Hex row.
    val wheelMaxSize = if (isCoui) {
        (screenHeightDp * 0.30f).dp.coerceIn(180.dp, 250.dp)
    } else {
        (screenHeightDp * 0.36f).dp.coerceIn(200.dp, 300.dp)
    }

    Column(
        modifier            = modifier
            .fillMaxWidth()
            .then(if (isCoui) Modifier.padding(top = 4.dp) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (isCoui) 12.dp else 16.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .then(if (isCoui) Modifier.padding(horizontal = CouiPageDefaults.horizontalMargin) else Modifier)
                .widthIn(max = wheelMaxSize)
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            val density    = LocalDensity.current
            val sizePx     = with(density) { maxWidth.toPx() }
            val ringWidth  = sizePx * 0.11f
            val outerR     = sizePx / 2f
            val innerR     = outerR - ringWidth
            val squareSide = innerR * sqrt(2f) * 0.9f
            val sqLeft     = sizePx / 2f - squareSide / 2f
            val sqTop      = sizePx / 2f - squareSide / 2f

            fun distanceToCenter(p: Offset): Float =
                sqrt((p.x - sizePx / 2f).pow(2) + (p.y - sizePx / 2f).pow(2))

            /**
             * Zone under a pointer position.
             *
             * The hue ring is the annulus `innerR..outerR` and the SV square keeps its corners at
             * `0.9 * innerR`, strictly inside `innerR`, so the two zones cannot overlap. A press
             * inside `innerR` but outside the square snaps to the nearest square edge.
             */
            fun zoneAt(p: Offset): DragZone {
                val d = distanceToCenter(p)
                return when {
                    d in innerR..outerR -> DragZone.RING
                    d <= innerR         -> DragZone.SQUARE
                    else                -> DragZone.NONE
                }
            }

            fun handleRing(p: Offset) {
                hue = (atan2(p.y - sizePx / 2f, p.x - sizePx / 2f)
                        * (180f / PI.toFloat()) + 360f) % 360f
            }
            fun handleSquareClamped(p: Offset) {
                val cx = p.x.coerceIn(sqLeft, sqLeft + squareSide)
                val cy = p.y.coerceIn(sqTop,  sqTop  + squareSide)
                sat = ((cx - sqLeft) / squareSide).coerceIn(0f, 1f)
                bri = (1f - (cy - sqTop) / squareSide).coerceIn(0f, 1f)
            }

            fun apply(zone: DragZone, p: Offset) {
                when (zone) {
                    DragZone.RING   -> handleRing(p)
                    DragZone.SQUARE -> handleSquareClamped(p)
                    DragZone.NONE   -> Unit
                }
            }

            androidx.compose.foundation.Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(squareSide, sqLeft, sqTop) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val zone = zoneAt(down.position)
                            if (zone == DragZone.NONE) return@awaitEachGesture
                            // Applies on the press itself, so a tap selects the touched point and
                            // a drag keeps the zone chosen on press instead of re-resolving it.
                            apply(zone, down.position)
                            down.consume()
                            drag(down.id) { change ->
                                apply(zone, change.position)
                                change.consume()
                            }
                        }
                    }
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val midR   = (outerR + innerR) / 2f

                drawIntoCanvas { canvas ->
                    val paint = android.graphics.Paint().apply {
                        shader      = AndroidSweepGradient(center.x, center.y, hueColors, null)
                        style       = android.graphics.Paint.Style.STROKE
                        strokeWidth = ringWidth
                        isAntiAlias = true
                    }
                    canvas.nativeCanvas.drawCircle(center.x, center.y, midR, paint)
                }

                val hRad = Math.toRadians(hue.toDouble())
                val ix   = center.x + midR * cos(hRad).toFloat()
                val iy   = center.y + midR * sin(hRad).toFloat()
                drawCircle(Color.White, ringWidth * 0.48f, Offset(ix, iy), style = Stroke(2.5.dp.toPx()))
                drawCircle(Color.hsv(hue, 1f, 1f), ringWidth * 0.38f, Offset(ix, iy))

                drawRect(
                    brush   = Brush.horizontalGradient(
                        colors = listOf(Color.White, Color.hsv(hue, 1f, 1f)),
                        startX = sqLeft, endX = sqLeft + squareSide
                    ),
                    topLeft = Offset(sqLeft, sqTop),
                    size    = Size(squareSide, squareSide)
                )
                drawRect(
                    brush   = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black),
                        startY = sqTop, endY = sqTop + squareSide
                    ),
                    topLeft = Offset(sqLeft, sqTop),
                    size    = Size(squareSide, squareSide)
                )

                val svX = sqLeft + sat * squareSide
                val svY = sqTop  + (1f - bri) * squareSide
                drawCircle(Color.White,   9.dp.toPx(), Offset(svX, svY), style = Stroke(3.dp.toPx()))
                drawCircle(Color.Black,   9.dp.toPx(), Offset(svX, svY), style = Stroke(1.dp.toPx()))
                drawCircle(currentColor,  6.dp.toPx(), Offset(svX, svY))
            }
        }

        if (LocalDesignSystem.current == DesignSystem.COUI) {
            var editHexOpen by remember { mutableStateOf(false) }
            // Seeded on open so the field keeps its text while the dialog animates out.
            var hexField by remember { mutableStateOf(TextFieldValue(hexInput)) }
            DsGroup(modifier = Modifier.fillMaxWidth()) {
                DsItem(
                    title = "Hex",
                    summary = hexInput,
                    icon = {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(currentColor, CircleShape)
                        )
                    },
                    showArrow = true,
                    onClick = {
                        hexField = TextFieldValue(hexInput)
                        editHexOpen = true
                    }
                )
            }
            val parsed = if (editHexOpen) parseHexColor(hexField.text) else null
            DsInputDialog(
                visible = editHexOpen,
                value = hexField,
                onValueChange = { hexField = it },
                inputFilter = { text ->
                    val clean = text.filter {
                        it.isDigit() || it in 'A'..'F' || it in 'a'..'f' || it == '#'
                    }
                    (if (clean.startsWith("#")) clean.take(7) else "#${clean.take(6)}").uppercase()
                },
                keyboardOptions = DsHexKeyboardOptions,
                onDismissRequest = { editHexOpen = false },
                title = "Hex",
                placeholder = "#6750A4",
                confirmText = stringResource(R.string.card_add_confirm),
                confirmEnabled = parsed != null,
                onConfirm = {
                    if (parsed != null) {
                        val arr = FloatArray(3)
                        android.graphics.Color.colorToHSV(parsed.toArgb(), arr)
                        hue = arr[0]; sat = arr[1]; bri = arr[2]
                        hexError = false
                    }
                    editHexOpen = false
                },
                dismissText = stringResource(R.string.card_add_cancel)
            )
        } else {
            val hexState = rememberSyncedTextFieldState(
                value = hexInput,
                onValueChange = { input ->
                    isEditingHex = true
                    hexError = false
                    hexInput = input
                }
            )
            val hexInputTransformation = rememberFilteringInputTransformation { input ->
                val clean = input.filter {
                    it.isDigit() || it in 'A'..'F' || it in 'a'..'f' || it == '#'
                }
                if (clean.startsWith("#")) clean.take(7)
                else "#${clean.take(6)}"
            }
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Surface(
                    modifier        = Modifier.size(48.dp),
                    shape           = org.cf0x.konamiku.ui.theme.AppTokens.shapes.control,
                    color           = currentColor,
                    border          = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {}

                OutlinedTextField(
                    state = hexState,
                    label          = { Text("Hex") },
                    placeholder    = { Text("#6750A4") },
                    lineLimits     = TextFieldLineLimits.SingleLine,
                    inputTransformation = hexInputTransformation,
                    shape          = org.cf0x.konamiku.ui.theme.AppTokens.shapes.control,
                    isError        = hexError,
                    supportingText = if (hexError) {{ Text("Invalid hex, format: #RRGGBB") }} else null,
                    textStyle      = MaterialTheme.typography.bodyLarge.merge(
                        org.cf0x.konamiku.ui.theme.MonospaceNumericStyle
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType   = KeyboardType.Ascii,
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction      = ImeAction.Done
                    ),
                    onKeyboardAction = {
                        val parsed = parseHexColor(hexState.text.toString())
                        if (parsed != null) {
                            val arr = FloatArray(3)
                            android.graphics.Color.colorToHSV(parsed.toArgb(), arr)
                            hue      = arr[0]; sat = arr[1]; bri = arr[2]
                            hexError = false
                        } else {
                            hexError = true
                        }
                        isEditingHex = false
                        focusManager.clearFocus()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun parseHexColor(input: String): Color? {
    val clean = input.removePrefix("#").trim().uppercase()
    if (clean.length != 6) return null
    if (clean.any { it !in '0'..'9' && it !in 'A'..'F' }) return null
    return runCatching {
        Color("#$clean".toColorInt())
    }.getOrNull()
}