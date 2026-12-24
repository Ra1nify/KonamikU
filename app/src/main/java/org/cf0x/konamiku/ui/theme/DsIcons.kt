package org.cf0x.konamiku.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR
import com.itos.coui.icons.CouiIcons
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.DesignSystem

/** Design-system-aware icon resolver using Material Symbols Rounded (M3E), COUI icons, and Lucide. */
object DsIcons {

    @Composable
    private fun pick(msResId: Int, coui: ImageVector): ImageVector =
        if (LocalDesignSystem.current == DesignSystem.COUI) {
            coui
        } else {
            ImageVector.vectorResource(msResId)
        }

    @Composable
    private fun pickLucide(msResId: Int, lucideResId: Int): ImageVector =
        if (LocalDesignSystem.current == DesignSystem.COUI) {
            ImageVector.vectorResource(lucideResId)
        } else {
            ImageVector.vectorResource(msResId)
        }

    @Composable
    fun navCards(selected: Boolean): ImageVector = if (selected) {
        pick(R.drawable.ms_credit_card_filled, CouiIcons.Filled.Album)
    } else {
        pick(R.drawable.ms_credit_card, CouiIcons.Outlined.Album)
    }

    @Composable
    fun navTools(selected: Boolean): ImageVector = if (selected) {
        pick(R.drawable.ms_build_filled, CouiIcons.Filled.WandSpark)
    } else {
        pick(R.drawable.ms_build, CouiIcons.Outlined.WandSpark)
    }

    @Composable
    fun navSettings(selected: Boolean): ImageVector = if (selected) {
        pick(R.drawable.ms_settings_filled, CouiIcons.Filled.Setting)
    } else {
        pick(R.drawable.ms_settings, CouiIcons.Outlined.Setting)
    }

    @Composable
    fun add(): ImageVector = pick(R.drawable.ms_add, CouiIcons.Filled.Add)

    @Composable
    fun search(): ImageVector = pickLucide(R.drawable.ms_search, LucideR.drawable.lucide_ic_search)

    @Composable
    fun delete(): ImageVector = pick(R.drawable.ms_delete, CouiIcons.Outlined.Delete)

    @Composable
    fun edit(): ImageVector = pickLucide(R.drawable.ms_edit, LucideR.drawable.lucide_ic_pencil)

    @Composable
    fun chevronDown(): ImageVector = pickLucide(R.drawable.ms_expand_more, LucideR.drawable.lucide_ic_chevron_down)

    @Composable
    fun back(): ImageVector = pickLucide(
        R.drawable.ms_arrow_back,
        LucideR.drawable.lucide_ic_arrow_left
    )

    @Composable
    fun nfc(active: Boolean): ImageVector = pickLucide(
        if (active) R.drawable.ms_nfc_filled else R.drawable.ms_nfc,
        LucideR.drawable.lucide_ic_smartphone_nfc
    )

    @Composable
    fun hcef(selected: Boolean): ImageVector = pickLucide(
        if (selected) R.drawable.ms_memory_filled else R.drawable.ms_memory,
        LucideR.drawable.lucide_ic_cpu
    )

    @Composable
    fun root(selected: Boolean): ImageVector = pickLucide(
        if (selected) R.drawable.ms_security_filled else R.drawable.ms_security,
        LucideR.drawable.lucide_ic_shield
    )

    @Composable
    fun xposed(selected: Boolean): ImageVector = pickLucide(
        if (selected) R.drawable.ms_extension_filled else R.drawable.ms_extension,
        LucideR.drawable.lucide_ic_puzzle
    )

    @Composable
    fun play(): ImageVector = pickLucide(R.drawable.ms_play, LucideR.drawable.lucide_ic_play)

    @Composable
    fun stop(): ImageVector = pickLucide(R.drawable.ms_stop, LucideR.drawable.lucide_ic_square)

    @Composable
    fun refresh(): ImageVector = pickLucide(R.drawable.ms_refresh, LucideR.drawable.lucide_ic_refresh_cw)

    @Composable
    fun check(): ImageVector = pickLucide(R.drawable.ms_check, LucideR.drawable.lucide_ic_check)

    @Composable
    fun close(): ImageVector = pick(R.drawable.ms_close, CouiIcons.Outlined.Close)

    @Composable
    fun copy(): ImageVector = pickLucide(R.drawable.ms_copy, LucideR.drawable.lucide_ic_copy)

    @Composable
    fun swap(): ImageVector = pickLucide(R.drawable.ms_swap_vert, LucideR.drawable.lucide_ic_arrow_up_down)

    @Composable
    fun compareArrows(): ImageVector = pickLucide(
        R.drawable.ms_compare_arrows,
        LucideR.drawable.lucide_ic_arrow_left_right
    )

    @Composable
    fun creditCardEmpty(): ImageVector = pickLucide(
        R.drawable.ms_credit_card,
        LucideR.drawable.lucide_ic_credit_card
    )

    @Composable
    fun chevronRight(): ImageVector = pick(
        R.drawable.ms_chevron_right,
        CouiIcons.Outlined.Next
    )

    @Composable
    fun expandLess(): ImageVector = pick(R.drawable.ms_expand_less, CouiIcons.Outlined.Back)

    @Composable
    fun designSystem(): ImageVector = pickLucide(R.drawable.ms_style, LucideR.drawable.lucide_ic_sparkles)

    @Composable
    fun navLayout(): ImageVector = pickLucide(R.drawable.ms_dashboard, LucideR.drawable.lucide_ic_layout_dashboard)

    @Composable
    fun darkMode(): ImageVector = pickLucide(R.drawable.ms_dark_mode, LucideR.drawable.lucide_ic_moon)

    @Composable
    fun palette(): ImageVector = pickLucide(R.drawable.ms_palette, LucideR.drawable.lucide_ic_palette)

    @Composable
    fun painter(): ImageVector = pickLucide(R.drawable.ms_brush, LucideR.drawable.lucide_ic_paintbrush)

    @Composable
    fun colorize(): ImageVector = pickLucide(R.drawable.ms_colorize, LucideR.drawable.lucide_ic_pipette)

    @Composable
    fun expressive(): ImageVector = pickLucide(R.drawable.ms_rounded_corner, LucideR.drawable.lucide_ic_square_round_corner)

    @Composable
    fun language(): ImageVector = pickLucide(R.drawable.ms_language, LucideR.drawable.lucide_ic_languages)

    @Composable
    fun payment(): ImageVector = pickLucide(R.drawable.ms_wallet, LucideR.drawable.lucide_ic_wallet)

    @Composable
    fun tune(): ImageVector = pickLucide(R.drawable.ms_tune, LucideR.drawable.lucide_ic_sliders_horizontal)

    @Composable
    fun exportImport(): ImageVector = pickLucide(R.drawable.ms_import_export, LucideR.drawable.lucide_ic_folder_sync)

    @Composable
    fun exportFile(): ImageVector = pickLucide(R.drawable.ms_upload_file, LucideR.drawable.lucide_ic_upload)

    @Composable
    fun importFile(): ImageVector = pickLucide(R.drawable.ms_download, LucideR.drawable.lucide_ic_download)

    @Composable
    fun update(): ImageVector = pickLucide(R.drawable.ms_system_update, LucideR.drawable.lucide_ic_cloud_download)

    @Composable
    fun schedule(): ImageVector = pickLucide(R.drawable.ms_schedule, LucideR.drawable.lucide_ic_clock)

    @Composable
    fun link(): ImageVector = pickLucide(R.drawable.ms_link, LucideR.drawable.lucide_ic_link)

    @Composable
    fun log(): ImageVector = pickLucide(R.drawable.ms_article, LucideR.drawable.lucide_ic_file_text)

    @Composable
    fun restart(): ImageVector = pickLucide(R.drawable.ms_restart_alt, LucideR.drawable.lucide_ic_rotate_ccw)

    @Composable
    fun devMode(): ImageVector = pickLucide(R.drawable.ms_code, LucideR.drawable.lucide_ic_code)

    @Composable
    fun cardName(): ImageVector = pickLucide(R.drawable.ms_edit, LucideR.drawable.lucide_ic_tag)

    @Composable
    fun cardIdm(): ImageVector = pickLucide(R.drawable.ms_credit_card, LucideR.drawable.lucide_ic_hash)

    @Composable
    fun headOverride(): ImageVector = pickLucide(R.drawable.ms_tune, LucideR.drawable.lucide_ic_binary)

    @Composable
    fun issuerDfc(): ImageVector = pickLucide(R.drawable.ms_style, LucideR.drawable.lucide_ic_building_2)

    @Composable
    fun spad0(): ImageVector = pickLucide(R.drawable.ms_code, LucideR.drawable.lucide_ic_braces)

    @Composable
    fun materialStyle(): ImageVector = pickLucide(R.drawable.ms_style, LucideR.drawable.lucide_ic_layers)

    @Composable
    fun info(): ImageVector = pick(R.drawable.ms_info, CouiIcons.Outlined.Info)

    private val sharkFinOutlined: ImageVector by lazy { buildSharkFinIcon(filled = false) }
    private val sharkFinFilled: ImageVector by lazy { buildSharkFinIcon(filled = true) }
    private val foxFaceTailOutlined: ImageVector by lazy { buildFoxFaceTailIcon(filled = false) }
    private val foxFaceTailFilled: ImageVector by lazy { buildFoxFaceTailIcon(filled = true) }
    private val dropletsOutlined: ImageVector by lazy { buildDropletsIcon(filled = false) }
    private val dropletsFilled: ImageVector by lazy { buildDropletsIcon(filled = true) }

    fun wavesSharkFin(filled: Boolean): ImageVector =
        if (filled) sharkFinFilled else sharkFinOutlined

    fun foxFaceTail(filled: Boolean): ImageVector =
        if (filled) foxFaceTailFilled else foxFaceTailOutlined

    fun droplets(filled: Boolean): ImageVector =
        if (filled) dropletsFilled else dropletsOutlined

    @Composable
    fun cardActivateIcon(id: String, filled: Boolean): ImageVector = when (id) {
        "play-stop" -> if (filled) stop() else play()
        "fox-face-tail" -> foxFaceTail(filled)
        "droplets" -> droplets(filled)
        "paw-print" -> cardLucideIcon(LucideR.drawable.lucide_ic_paw_print, R.drawable.ic_card_paw_print_filled, filled)
        "rocket" -> cardLucideIcon(LucideR.drawable.lucide_ic_rocket, R.drawable.ic_card_rocket_filled, filled)
        "sparkles" -> cardLucideIcon(LucideR.drawable.lucide_ic_sparkles, R.drawable.ic_card_sparkles_filled, filled)
        "joystick" -> cardLucideIcon(LucideR.drawable.lucide_ic_joystick, R.drawable.ic_card_joystick_filled, filled)
        "radio" -> cardLucideIcon(LucideR.drawable.lucide_ic_radio, R.drawable.ic_card_radio_filled, filled)
        "flower" -> cardLucideIcon(LucideR.drawable.lucide_ic_flower, R.drawable.ic_card_flower_filled, filled)
        "sun" -> cardLucideIcon(LucideR.drawable.lucide_ic_sun, R.drawable.ic_card_sun_filled, filled)
        "eye" -> cardLucideIcon(LucideR.drawable.lucide_ic_eye, R.drawable.ic_card_eye_filled, filled)
        "music" -> cardLucideIcon(LucideR.drawable.lucide_ic_music, R.drawable.ic_card_music_filled, filled)
        "cherry" -> cardLucideIcon(LucideR.drawable.lucide_ic_cherry, R.drawable.ic_card_cherry_filled, filled)
        "egg-fried" -> cardLucideIcon(LucideR.drawable.lucide_ic_egg_fried, R.drawable.ic_card_egg_fried_filled, filled)
        "bubbles" -> cardLucideIcon(LucideR.drawable.lucide_ic_bubbles, R.drawable.ic_card_bubbles_filled, filled)
        "orbit" -> cardLucideIcon(LucideR.drawable.lucide_ic_orbit, R.drawable.ic_card_orbit_filled, filled)
        "house-heart" -> cardLucideIcon(LucideR.drawable.lucide_ic_house_heart, R.drawable.ic_card_house_heart_filled, filled)
        "camera" -> cardLucideIcon(LucideR.drawable.lucide_ic_camera, R.drawable.ic_card_camera_filled, filled)
        "map-pin" -> cardLucideIcon(LucideR.drawable.lucide_ic_map_pin, R.drawable.ic_card_map_pin_filled, filled)
        "gift" -> cardLucideIcon(LucideR.drawable.lucide_ic_gift, R.drawable.ic_card_gift_filled, filled)
        else -> wavesSharkFin(filled)
    }

    @Composable
    private fun cardLucideIcon(outlineRes: Int, filledRes: Int, filled: Boolean): ImageVector =
        ImageVector.vectorResource(if (filled) filledRes else outlineRes)

    private fun buildSharkFinIcon(filled: Boolean): ImageVector {
        val stroke = SolidColor(Color.Black)
        return ImageVector.Builder(
            name = if (filled) "WavesSharkFinFilled" else "WavesSharkFinOutlined",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            if (filled) {
                // Top shark fin fill.
                path(
                    fill = stroke,
                    fillAlpha = 1f,
                    stroke = stroke,
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(17.3f, 14.8f)
                    curveTo(15.3f, 11f, 15.8f, 6.2f, 19f, 3f)
                    curveTo(11.6f, 3f, 5.6f, 8.7f, 5.1f, 16f)
                    curveTo(6.7f, 15.6f, 7.5f, 14f, 9.5f, 14f)
                    curveTo(12.1f, 14f, 11.9f, 16f, 14.5f, 16f)
                    curveTo(15.8f, 16f, 16.6f, 15.4f, 17.3f, 14.8f)
                    close()
                }
            } else {
                path(
                    stroke = stroke,
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round
                ) {
                    moveTo(17.3f, 14.8f)
                    curveTo(15.3f, 11f, 15.8f, 6.2f, 19f, 3f)
                    curveTo(11.6f, 3f, 5.6f, 8.7f, 5.1f, 16f)
                }
            }
            path(
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 15f)
                curveTo(2.6f, 15.5f, 3.2f, 16f, 4.5f, 16f)
                curveTo(7f, 16f, 7f, 14f, 9.5f, 14f)
                curveTo(12.1f, 14f, 11.9f, 16f, 14.5f, 16f)
                curveTo(17f, 16f, 17f, 14f, 19.5f, 14f)
                curveTo(20.8f, 14f, 21.4f, 14.5f, 22f, 15f)
            }
            path(
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 21f)
                curveTo(2.6f, 21.5f, 3.2f, 22f, 4.5f, 22f)
                curveTo(7f, 22f, 7f, 20f, 9.5f, 20f)
                curveTo(12.1f, 20f, 11.9f, 22f, 14.5f, 22f)
                curveTo(17f, 22f, 17f, 20f, 19.5f, 20f)
                curveTo(20.8f, 20f, 21.4f, 20.5f, 22f, 21f)
            }
        }.build()
    }

    private fun buildFoxFaceTailIcon(filled: Boolean): ImageVector {
        val stroke = SolidColor(Color.Black)
        return ImageVector.Builder(
            name = if (filled) "FoxFaceTailFilled" else "FoxFaceTailOutlined",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            if (filled) {
                // Tail fill.
                path(
                    fill = stroke,
                    fillAlpha = 1f,
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(2.2f, 15f)
                    horizontalLineTo(9f)
                    curveTo(10.2f, 15.5f, 11.4f, 16f, 12f, 16f)
                    curveTo(13f, 16f, 20f, 13f, 21.3f, 10.5f)
                    curveTo(21.8f, 11.4f, 22f, 12.4f, 22f, 13.5f)
                    curveTo(22f, 18.2f, 17.5f, 22f, 12f, 22f)
                    curveTo(7.1f, 22f, 3f, 19f, 2.2f, 15f)
                    close()
                }
            }
            path(
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.9f, 8.3f)
                curveTo(20.6f, 7f, 21f, 5.6f, 21f, 4f)
                curveToRelative(0f, -0.6f, -0.4f, -1f, -1f, -1f)
                curveToRelative(-2.3f, 0f, -4.3f, 0.8f, -5.9f, 2.2f)
                arcTo(14.92f, 14.92f, 0f, isMoreThanHalf = false, isPositiveArc = false, 9.9f, 5.2f)
                arcTo(8.78f, 8.78f, 0f, isMoreThanHalf = false, isPositiveArc = false, 4f, 3f)
                curveToRelative(-0.6f, 0f, -1f, 0.4f, -1f, 1f)
                curveToRelative(0f, 1.6f, 0.4f, 3f, 1.1f, 4.3f)
                curveToRelative(-0.6f, 0.7f, -1.1f, 1.4f, -1.4f, 2.2f)
                curveTo(4f, 13f, 11f, 16f, 12f, 16f)
                reflectiveCurveToRelative(8f, -3f, 9.3f, -5.5f)
                curveToRelative(-0.3f, -0.8f, -0.8f, -1.5f, -1.4f, -2.2f)
            }
            path(
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 9f)
                verticalLineToRelative(0.5f)
            }
            path(
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 13f)
                horizontalLineToRelative(-2f)
            }
            path(
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 16f)
                verticalLineToRelative(-3f)
            }
            path(
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 9f)
                verticalLineToRelative(0.5f)
            }
            path(
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.3f, 20.5f)
                arcTo(6.87f, 6.87f, 0f, isMoreThanHalf = false, isPositiveArc = false, 9f, 15f)
                horizontalLineTo(2.2f)
                curveToRelative(0.8f, 4f, 4.9f, 7f, 9.8f, 7f)
                curveToRelative(5.5f, 0f, 10f, -3.8f, 10f, -8.5f)
                curveToRelative(0f, -1.1f, -0.2f, -2.1f, -0.7f, -3f)
            }
        }.build()
    }

    private fun buildDropletsIcon(filled: Boolean): ImageVector {
        val stroke = SolidColor(Color.Black)
        return ImageVector.Builder(
            name = if (filled) "DropletsFilled" else "DropletsOutlined",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.56f, 6.6f)
                arcTo(10.97f, 10.97f, 0f, isMoreThanHalf = false, isPositiveArc = false, 14f, 3.02f)
                curveToRelative(0.5f, 2.5f, 2f, 4.9f, 4f, 6.5f)
                reflectiveCurveToRelative(3f, 3.5f, 3f, 5.5f)
                arcTo(6.98f, 6.98f, 0f, isMoreThanHalf = false, isPositiveArc = true, 9.09f, 19.99f)
            }
            path(
                fill = if (filled) stroke else null,
                fillAlpha = 1f,
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathFillType = PathFillType.NonZero
            ) {
                moveTo(7f, 16.3f)
                curveToRelative(2.2f, 0f, 4f, -1.83f, 4f, -4.05f)
                curveToRelative(0f, -1.16f, -0.57f, -2.26f, -1.71f, -3.19f)
                reflectiveCurveTo(7.29f, 6.75f, 7f, 5.3f)
                curveToRelative(-0.29f, 1.45f, -1.14f, 2.84f, -2.29f, 3.76f)
                reflectiveCurveTo(3f, 11.1f, 3f, 12.25f)
                curveToRelative(0f, 2.22f, 1.8f, 4.05f, 4f, 4.05f)
                close()
            }
        }.build()
    }
}
