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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.composables.icons.lucide.R as LucideR
import com.itos.coui.icons.CouiIcons
import org.cf0x.konamiku.data.DesignSystem

/** Design-system-aware icon resolver using Material Icons, COUI component/nav icons, and Lucide. */
object DsIcons {

    @Composable
    private fun pick(m3: ImageVector, coui: ImageVector): ImageVector =
        if (LocalDesignSystem.current == DesignSystem.COUI) coui else m3

    @Composable
    private fun pickLucide(m3: ImageVector, lucideResId: Int): ImageVector =
        if (LocalDesignSystem.current == DesignSystem.COUI) {
            ImageVector.vectorResource(lucideResId)
        } else {
            m3
        }

    @Composable
    fun navCards(selected: Boolean): ImageVector = if (selected) {
        pick(Icons.Filled.CreditCard, CouiIcons.Filled.Album)
    } else {
        pick(Icons.Outlined.CreditCard, CouiIcons.Outlined.Album)
    }

    @Composable
    fun navTools(selected: Boolean): ImageVector = if (selected) {
        pick(Icons.Filled.Build, CouiIcons.Filled.WandSpark)
    } else {
        pick(Icons.Outlined.Build, CouiIcons.Outlined.WandSpark)
    }

    @Composable
    fun navSettings(selected: Boolean): ImageVector = if (selected) {
        pick(Icons.Filled.Settings, CouiIcons.Filled.Setting)
    } else {
        pick(Icons.Outlined.Settings, CouiIcons.Outlined.Setting)
    }

    @Composable
    fun add(): ImageVector = pick(Icons.Default.Add, CouiIcons.Filled.Add)

    @Composable
    fun search(): ImageVector = pickLucide(Icons.Default.Search, LucideR.drawable.lucide_ic_search)

    @Composable
    fun delete(): ImageVector = pick(Icons.Outlined.Delete, CouiIcons.Outlined.Delete)

    @Composable
    fun edit(): ImageVector = pickLucide(Icons.Outlined.Edit, LucideR.drawable.lucide_ic_pencil)

    @Composable
    fun chevronDown(): ImageVector = pickLucide(Icons.Default.ExpandMore, LucideR.drawable.lucide_ic_chevron_down)

    @Composable
    fun nfc(active: Boolean): ImageVector = pickLucide(
        if (active) Icons.Filled.Nfc else Icons.Outlined.Nfc,
        LucideR.drawable.lucide_ic_nfc
    )

    @Composable
    fun hcef(selected: Boolean): ImageVector = pickLucide(
        if (selected) Icons.Filled.Memory else Icons.Outlined.Memory,
        LucideR.drawable.lucide_ic_cpu
    )

    @Composable
    fun root(selected: Boolean): ImageVector = pickLucide(
        if (selected) Icons.Filled.Security else Icons.Outlined.Security,
        LucideR.drawable.lucide_ic_shield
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
    fun refresh(): ImageVector = pickLucide(Icons.Default.Refresh, LucideR.drawable.lucide_ic_refresh_cw)

    @Composable
    fun check(): ImageVector = pickLucide(Icons.Default.Check, LucideR.drawable.lucide_ic_check)

    @Composable
    fun close(): ImageVector = pick(Icons.Default.Close, CouiIcons.Outlined.Close)

    @Composable
    fun copy(): ImageVector = pickLucide(Icons.Outlined.ContentCopy, LucideR.drawable.lucide_ic_copy)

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
        LucideR.drawable.lucide_ic_credit_card
    )

    @Composable
    fun chevronRight(): ImageVector = pick(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        CouiIcons.Outlined.Next
    )

    @Composable
    fun expandLess(): ImageVector = pick(Icons.Default.ExpandLess, CouiIcons.Outlined.Back)

    @Composable
    fun designSystem(): ImageVector = pickLucide(Icons.Outlined.Style, LucideR.drawable.lucide_ic_sparkles)

    @Composable
    fun navLayout(): ImageVector = pickLucide(Icons.Outlined.Dashboard, LucideR.drawable.lucide_ic_layout_dashboard)

    @Composable
    fun darkMode(): ImageVector = pickLucide(Icons.Outlined.DarkMode, LucideR.drawable.lucide_ic_moon)

    @Composable
    fun palette(): ImageVector = pickLucide(Icons.Outlined.Palette, LucideR.drawable.lucide_ic_palette)

    @Composable
    fun painter(): ImageVector = pickLucide(Icons.Outlined.Brush, LucideR.drawable.lucide_ic_paintbrush)

    @Composable
    fun colorize(): ImageVector = pickLucide(Icons.Outlined.Colorize, LucideR.drawable.lucide_ic_pipette)

    @Composable
    fun expressive(): ImageVector = pickLucide(Icons.Outlined.RoundedCorner, LucideR.drawable.lucide_ic_square_round_corner)

    @Composable
    fun language(): ImageVector = pickLucide(Icons.Outlined.Language, LucideR.drawable.lucide_ic_languages)

    @Composable
    fun payment(): ImageVector = pickLucide(Icons.Outlined.AccountBalanceWallet, LucideR.drawable.lucide_ic_wallet)

    @Composable
    fun tune(): ImageVector = pickLucide(Icons.Outlined.Tune, LucideR.drawable.lucide_ic_sliders_horizontal)

    @Composable
    fun exportImport(): ImageVector = pickLucide(Icons.Outlined.ImportExport, LucideR.drawable.lucide_ic_folder_sync)

    @Composable
    fun exportFile(): ImageVector = pickLucide(Icons.Outlined.UploadFile, LucideR.drawable.lucide_ic_upload)

    @Composable
    fun importFile(): ImageVector = pickLucide(Icons.Outlined.Download, LucideR.drawable.lucide_ic_download)

    @Composable
    fun update(): ImageVector = pickLucide(Icons.Outlined.SystemUpdate, LucideR.drawable.lucide_ic_cloud_download)

    @Composable
    fun schedule(): ImageVector = pickLucide(Icons.Outlined.Schedule, LucideR.drawable.lucide_ic_clock)

    @Composable
    fun link(): ImageVector = pickLucide(Icons.Outlined.Link, LucideR.drawable.lucide_ic_link)

    @Composable
    fun log(): ImageVector = pickLucide(Icons.AutoMirrored.Outlined.Article, LucideR.drawable.lucide_ic_file_text)

    @Composable
    fun restart(): ImageVector = pickLucide(Icons.Outlined.RestartAlt, LucideR.drawable.lucide_ic_rotate_ccw)

    @Composable
    fun devMode(): ImageVector = pickLucide(Icons.Outlined.Code, LucideR.drawable.lucide_ic_code)

    @Composable
    fun info(): ImageVector = pick(Icons.Outlined.Info, CouiIcons.Outlined.Info)
}
