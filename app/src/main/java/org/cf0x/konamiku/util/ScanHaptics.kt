package org.cf0x.konamiku.util

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import org.cf0x.konamiku.data.ScanHapticStyle

/**
 * Tactile feedback presets for FeliCa card scan confirmation and settings preview.
 * Uses API 31+ [VibratorManager] and linear-motor [VibrationEffect.Composition] primitives
 * when supported, falling back to tuned waveforms on standard vibrators.
 */
object ScanHaptics {

    fun vibrate(context: Context, style: ScanHapticStyle) {
        if (style == ScanHapticStyle.OFF) return
        runCatching {
            val manager = context.getSystemService(VibratorManager::class.java) ?: return
            val vibrator = manager.defaultVibrator
            if (!vibrator.hasVibrator()) return
            val effect = buildEffect(vibrator, style) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_NOTIFICATION)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                vibrator.vibrate(effect)
            }
        }.ignore()
    }

    private fun buildEffect(vibrator: Vibrator, style: ScanHapticStyle): VibrationEffect? =
        when (style) {
            ScanHapticStyle.OFF -> null
            ScanHapticStyle.DOUBLE_TAP -> {
                when {
                    vibrator.areAllPrimitivesSupported(
                        VibrationEffect.Composition.PRIMITIVE_CLICK,
                        VibrationEffect.Composition.PRIMITIVE_THUD
                    ) -> VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.6f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f, 55)
                        .compose()
                    vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK) ->
                        VibrationEffect.startComposition()
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.6f)
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 55)
                            .compose()
                    else -> VibrationEffect.createWaveform(
                        longArrayOf(0, 20, 55, 40),
                        intArrayOf(0, 140, 0, 255),
                        -1
                    )
                }
            }
            ScanHapticStyle.ARCADE_TRIPLE -> {
                if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.45f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.7f, 45)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 45)
                        .compose()
                } else {
                    VibrationEffect.createWaveform(
                        longArrayOf(0, 18, 45, 22, 45, 36),
                        intArrayOf(0, 120, 0, 180, 0, 255),
                        -1
                    )
                }
            }
            ScanHapticStyle.SINGLE_CLICK -> {
                if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f)
                        .compose()
                } else {
                    VibrationEffect.createOneShot(24, 200)
                }
            }
        }
}
