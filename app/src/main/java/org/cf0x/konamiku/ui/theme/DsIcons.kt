package org.cf0x.konamiku.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.ImportExport
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UploadFile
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
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.BankCard
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.DisplayBrightness
import top.yukonga.miuix.kmp.icon.symbol.Document
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.ExpandLess
import top.yukonga.miuix.kmp.icon.symbol.ExpandMore1
import top.yukonga.miuix.kmp.icon.symbol.HtmlViewer
import top.yukonga.miuix.kmp.icon.symbol.IdCard
import top.yukonga.miuix.kmp.icon.symbol.Import
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Layers
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Log1
import top.yukonga.miuix.kmp.icon.symbol.Maintenance
import top.yukonga.miuix.kmp.icon.symbol.MoveFile
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.icon.symbol.NoCardSelected
import top.yukonga.miuix.kmp.icon.symbol.NumeralSystemConversion
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Processor
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Reset
import top.yukonga.miuix.kmp.icon.symbol.Schedule
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Security1
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.Sidebar
import top.yukonga.miuix.kmp.icon.symbol.Store
import top.yukonga.miuix.kmp.icon.symbol.SystemPersonalization
import top.yukonga.miuix.kmp.icon.symbol.SystemUpdate
import top.yukonga.miuix.kmp.icon.symbol.Tags
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.ThemeCategories
import top.yukonga.miuix.kmp.icon.symbol.Translate
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.Wallet
import top.yukonga.miuix.kmp.icon.symbol.Wallpaper
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import org.cf0x.konamiku.data.DesignSystem

/**
 * Design-system-aware icon resolver: Material Icons, COUI component/nav icons, Lucide and,
 * for MIUIX, HyperOS symbols (Lucide where HyperOS has no matching symbol).
 */
object DsIcons {

    private val symbolVectors = HashMap<VariableSymbol, ImageVector>()

    /** Symbol outlines are decoded once per process; composition runs on the main thread. */
    private fun symbol(symbol: VariableSymbol): ImageVector =
        symbolVectors.getOrPut(symbol) { symbol.toImageVector(SymbolWeights.Regular) }

    @Composable
    private fun pick(m3: ImageVector, coui: ImageVector, miuix: VariableSymbol): ImageVector =
        when (LocalDesignSystem.current) {
            DesignSystem.COUI -> coui
            DesignSystem.MIUIX -> symbol(miuix)
            DesignSystem.MATERIAL_YOU -> m3
        }

    @Composable
    private fun pickLucide(m3: ImageVector, lucideResId: Int, miuix: VariableSymbol? = null): ImageVector {
        val designSystem = LocalDesignSystem.current
        return when {
            designSystem == DesignSystem.MATERIAL_YOU -> m3
            designSystem == DesignSystem.MIUIX && miuix != null -> symbol(miuix)
            else -> ImageVector.vectorResource(lucideResId)
        }
    }

    @Composable
    fun navCards(selected: Boolean): ImageVector = if (selected) {
        pick(Icons.Filled.CreditCard, CouiIcons.Filled.Album, MiuixIcons.Symbol.BankCard)
    } else {
        pick(Icons.Outlined.CreditCard, CouiIcons.Outlined.Album, MiuixIcons.Symbol.BankCard)
    }

    @Composable
    fun navTools(selected: Boolean): ImageVector = if (selected) {
        pick(Icons.Filled.Build, CouiIcons.Filled.WandSpark, MiuixIcons.Symbol.Maintenance)
    } else {
        pick(Icons.Outlined.Build, CouiIcons.Outlined.WandSpark, MiuixIcons.Symbol.Maintenance)
    }

    @Composable
    fun navSettings(selected: Boolean): ImageVector = if (selected) {
        pick(Icons.Filled.Settings, CouiIcons.Filled.Setting, MiuixIcons.Symbol.Settings)
    } else {
        pick(Icons.Outlined.Settings, CouiIcons.Outlined.Setting, MiuixIcons.Symbol.Settings)
    }

    @Composable
    fun add(): ImageVector = pick(Icons.Default.Add, CouiIcons.Filled.Add, MiuixIcons.Symbol.Add)

    @Composable
    fun search(): ImageVector =
        pickLucide(Icons.Default.Search, LucideR.drawable.lucide_ic_search, MiuixIcons.Symbol.Search)

    @Composable
    fun delete(): ImageVector = pick(Icons.Outlined.Delete, CouiIcons.Outlined.Delete, MiuixIcons.Symbol.Delete)

    @Composable
    fun edit(): ImageVector =
        pickLucide(Icons.Outlined.Edit, LucideR.drawable.lucide_ic_pencil, MiuixIcons.Symbol.Edit)

    @Composable
    fun chevronDown(): ImageVector =
        pickLucide(Icons.Default.ExpandMore, LucideR.drawable.lucide_ic_chevron_down, MiuixIcons.Symbol.ExpandMore1)

    @Composable
    fun nfc(active: Boolean): ImageVector = pickLucide(
        if (active) Icons.Filled.Nfc else Icons.Outlined.Nfc,
        LucideR.drawable.lucide_ic_smartphone_nfc
    )

    @Composable
    fun hcef(selected: Boolean): ImageVector = pickLucide(
        if (selected) Icons.Filled.Memory else Icons.Outlined.Memory,
        LucideR.drawable.lucide_ic_cpu,
        MiuixIcons.Symbol.Processor
    )

    @Composable
    fun root(selected: Boolean): ImageVector = pickLucide(
        if (selected) Icons.Filled.Security else Icons.Outlined.Security,
        LucideR.drawable.lucide_ic_shield,
        MiuixIcons.Symbol.Security1
    )

    @Composable
    fun xposed(selected: Boolean): ImageVector = pickLucide(
        if (selected) Icons.Filled.Extension else Icons.Outlined.Extension,
        LucideR.drawable.lucide_ic_puzzle
    )

    @Composable
    fun play(): ImageVector = pickLucide(Icons.Filled.PlayArrow, LucideR.drawable.lucide_ic_play)

    @Composable
    fun stop(): ImageVector = pickLucide(Icons.Filled.Stop, LucideR.drawable.lucide_ic_square)

    @Composable
    fun refresh(): ImageVector =
        pickLucide(Icons.Default.Refresh, LucideR.drawable.lucide_ic_refresh_cw, MiuixIcons.Symbol.Refresh)

    @Composable
    fun check(): ImageVector = pickLucide(Icons.Default.Check, LucideR.drawable.lucide_ic_check, MiuixIcons.Symbol.Ok)

    @Composable
    fun close(): ImageVector = pick(Icons.Default.Close, CouiIcons.Outlined.Close, MiuixIcons.Symbol.Close1)

    @Composable
    fun copy(): ImageVector =
        pickLucide(Icons.Outlined.ContentCopy, LucideR.drawable.lucide_ic_copy, MiuixIcons.Symbol.Copy)

    @Composable
    fun swap(): ImageVector = pickLucide(Icons.Filled.SwapVert, LucideR.drawable.lucide_ic_arrow_up_down)

    @Composable
    fun compareArrows(): ImageVector = pickLucide(
        Icons.AutoMirrored.Outlined.CompareArrows,
        LucideR.drawable.lucide_ic_arrow_left_right
    )

    @Composable
    fun creditCardEmpty(): ImageVector = pickLucide(
        Icons.Outlined.CreditCard,
        LucideR.drawable.lucide_ic_credit_card,
        MiuixIcons.Symbol.NoCardSelected
    )

    @Composable
    fun chevronRight(): ImageVector = pick(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        CouiIcons.Outlined.Next,
        MiuixIcons.Symbol.Next
    )

    @Composable
    fun expandLess(): ImageVector = pick(Icons.Default.ExpandLess, CouiIcons.Outlined.Back, MiuixIcons.Symbol.ExpandLess)

    @Composable
    fun designSystem(): ImageVector = pickLucide(
        Icons.Outlined.Style,
        LucideR.drawable.lucide_ic_sparkles,
        MiuixIcons.Symbol.SystemPersonalization
    )

    @Composable
    fun navLayout(): ImageVector = pickLucide(
        Icons.Outlined.Dashboard,
        LucideR.drawable.lucide_ic_layout_dashboard,
        MiuixIcons.Symbol.Sidebar
    )

    @Composable
    fun darkMode(): ImageVector =
        pickLucide(Icons.Outlined.DarkMode, LucideR.drawable.lucide_ic_moon, MiuixIcons.Symbol.DisplayBrightness)

    @Composable
    fun palette(): ImageVector =
        pickLucide(Icons.Outlined.Palette, LucideR.drawable.lucide_ic_palette, MiuixIcons.Symbol.Theme)

    @Composable
    fun painter(): ImageVector =
        pickLucide(Icons.Outlined.Brush, LucideR.drawable.lucide_ic_paintbrush, MiuixIcons.Symbol.Wallpaper)

    @Composable
    fun colorize(): ImageVector =
        pickLucide(Icons.Outlined.Colorize, LucideR.drawable.lucide_ic_pipette, MiuixIcons.Symbol.ThemeCategories)

    @Composable
    fun expressive(): ImageVector = pickLucide(Icons.Outlined.RoundedCorner, LucideR.drawable.lucide_ic_square_round_corner)

    @Composable
    fun language(): ImageVector =
        pickLucide(Icons.Outlined.Language, LucideR.drawable.lucide_ic_languages, MiuixIcons.Symbol.Translate)

    @Composable
    fun payment(): ImageVector =
        pickLucide(Icons.Outlined.AccountBalanceWallet, LucideR.drawable.lucide_ic_wallet, MiuixIcons.Symbol.Wallet)

    @Composable
    fun tune(): ImageVector =
        pickLucide(Icons.Outlined.Tune, LucideR.drawable.lucide_ic_sliders_horizontal, MiuixIcons.Symbol.Tune)

    @Composable
    fun exportImport(): ImageVector =
        pickLucide(Icons.Outlined.ImportExport, LucideR.drawable.lucide_ic_folder_sync, MiuixIcons.Symbol.MoveFile)

    @Composable
    fun exportFile(): ImageVector =
        pickLucide(Icons.Outlined.UploadFile, LucideR.drawable.lucide_ic_upload, MiuixIcons.Symbol.Share)

    @Composable
    fun importFile(): ImageVector =
        pickLucide(Icons.Outlined.Download, LucideR.drawable.lucide_ic_download, MiuixIcons.Symbol.Import)

    @Composable
    fun update(): ImageVector =
        pickLucide(Icons.Outlined.SystemUpdate, LucideR.drawable.lucide_ic_cloud_download, MiuixIcons.Symbol.SystemUpdate)

    @Composable
    fun schedule(): ImageVector =
        pickLucide(Icons.Outlined.Schedule, LucideR.drawable.lucide_ic_clock, MiuixIcons.Symbol.Schedule)

    @Composable
    fun link(): ImageVector = pickLucide(Icons.Outlined.Link, LucideR.drawable.lucide_ic_link, MiuixIcons.Symbol.Link)

    @Composable
    fun log(): ImageVector =
        pickLucide(Icons.AutoMirrored.Outlined.Article, LucideR.drawable.lucide_ic_file_text, MiuixIcons.Symbol.Log1)

    @Composable
    fun restart(): ImageVector =
        pickLucide(Icons.Outlined.RestartAlt, LucideR.drawable.lucide_ic_rotate_ccw, MiuixIcons.Symbol.Reset)

    @Composable
    fun devMode(): ImageVector =
        pickLucide(Icons.Outlined.Code, LucideR.drawable.lucide_ic_code, MiuixIcons.Symbol.HtmlViewer)

    @Composable
    fun cardName(): ImageVector = pickLucide(Icons.Outlined.Edit, LucideR.drawable.lucide_ic_tag, MiuixIcons.Symbol.Tags)

    @Composable
    fun cardIdm(): ImageVector =
        pickLucide(Icons.Outlined.CreditCard, LucideR.drawable.lucide_ic_hash, MiuixIcons.Symbol.IdCard)

    @Composable
    fun headOverride(): ImageVector = pickLucide(
        Icons.Outlined.Tune,
        LucideR.drawable.lucide_ic_binary,
        MiuixIcons.Symbol.NumeralSystemConversion
    )

    @Composable
    fun issuerDfc(): ImageVector =
        pickLucide(Icons.Outlined.Style, LucideR.drawable.lucide_ic_building_2, MiuixIcons.Symbol.Store)

    @Composable
    fun spad0(): ImageVector =
        pickLucide(Icons.Outlined.Code, LucideR.drawable.lucide_ic_braces, MiuixIcons.Symbol.Document)

    @Composable
    fun materialStyle(): ImageVector =
        pickLucide(Icons.Outlined.Style, LucideR.drawable.lucide_ic_layers, MiuixIcons.Symbol.Layers)

    @Composable
    fun info(): ImageVector = pick(Icons.Outlined.Info, CouiIcons.Outlined.Info, MiuixIcons.Symbol.Info)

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
        else -> wavesSharkFin(filled)
    }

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
