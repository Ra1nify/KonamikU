package org.cf0x.konamiku.data

import android.content.Context
import org.cf0x.konamiku.util.KonamikuLog as Log
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.materialkolor.PaletteStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.cf0x.konamiku.R
import org.cf0x.konamiku.util.SystemPropertyHelper

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class NavigationMode { AUTO, BOTTOM, RAIL }
enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class ColorSource { MONET, PRESET, CUSTOM }
enum class DesignSystem {
    MATERIAL_YOU, COUI, MIUIX;

    companion object {
        private val MIUI_PROPS = listOf(
            "ro.mi.os.version.name",
            "ro.mi.os.version.code",
            "ro.miui.ui.version.name",
            "ro.miui.ui.version.code"
        )

        private val OPLUS_PROPS = listOf(
            "ro.build.version.oplusrom",
            "ro.build.version.opporom",
            "ro.build.version.realmeui",
            "ro.oxygen.version"
        )

        private val cachedDefault: DesignSystem by lazy {
            detectFromProperties { key -> SystemPropertyHelper.get(key) }
        }

        /**
         * Detects the initial default [DesignSystem] from ROM-level system properties
         * (so Xiaomi/Oplus hardware running AOSP/custom ROMs still defaults to Material You).
         */
        internal fun detectFromProperties(getProp: (String) -> String): DesignSystem = when {
            MIUI_PROPS.any { getProp(it).isNotBlank() } -> MIUIX
            OPLUS_PROPS.any { getProp(it).isNotBlank() } -> COUI
            else -> MATERIAL_YOU
        }

        fun defaultForDevice(): DesignSystem = cachedDefault
    }
}
enum class CouiColorMode { NATIVE, ACCENT }
enum class CouiMaterialStyle { SOLID, BLUR, GLASS }
enum class MiuixColorMode { NATIVE, MONET }
@Deprecated("Use per-card CardEmuConfig atomic flags instead")
enum class EmuMode { NORMAL, COMPAT, NATIVE }
enum class UpdateInterval(val millis: Long) {
    OFF(0),
    MIN_30(30 * 60 * 1000L),
    HOUR_1(60 * 60 * 1000L),
    HOUR_2(2 * 60 * 60 * 1000L),
    HOUR_6(6 * 60 * 60 * 1000L),
    HOUR_12(12 * 60 * 60 * 1000L),
    HOUR_24(24 * 60 * 60 * 1000L),
    DAY_3(3 * 24 * 60 * 60 * 1000L),
    DAY_7(7 * 24 * 60 * 60 * 1000L);
}

enum class UpdateMode { GITHUB, PROXY }

enum class AppLocale(val tag: String, val labelRes: Int) {
    SYSTEM("", R.string.setting_language_system),
    ZH_CN("zh-CN", R.string.setting_language_zh),
    ZH_TW("zh-TW", R.string.setting_language_zh_tw),
    ZH_HK("zh-HK", R.string.setting_language_zh_hk),
    JA("ja", R.string.setting_language_ja),
    KO("ko", R.string.setting_language_ko),
    FR("fr", R.string.setting_language_fr),
    EN_US("en-US", R.string.setting_language_en);

    fun toLocale(): java.util.Locale = when (this) {
        SYSTEM -> java.util.Locale.getDefault()
        ZH_CN  -> java.util.Locale.CHINA
        ZH_TW  -> java.util.Locale.TAIWAN
        ZH_HK  -> java.util.Locale("zh", "HK")
        JA     -> java.util.Locale.JAPAN
        KO     -> java.util.Locale.KOREA
        FR     -> java.util.Locale.FRANCE
        EN_US  -> java.util.Locale.US
    }

    companion object {
        /** Match a system BCP-47 tag to the best AppLocale using Locale-level comparison. */
        fun fromSystemTag(tag: String): AppLocale? {
            if (tag.isBlank()) return null
            val sysLocale = java.util.Locale.forLanguageTag(tag)
            return entries.firstOrNull { entry ->
                if (entry.tag.isBlank()) return@firstOrNull false
                val e = entry.toLocale()
                e.language == sysLocale.language &&
                (sysLocale.country.isBlank() || e.country == sysLocale.country)
            }
        }
    }
}

class AppDataStore(private val context: Context) {

    private object Keys {
        val NAV_MODE           = stringPreferencesKey("navigation_mode")
        val THEME_MODE         = stringPreferencesKey("theme_mode")
        val COLOR_SOURCE       = stringPreferencesKey("color_source")
        val PRESET_COLOR       = intPreferencesKey("preset_color")
        val ACTIVE_CARD_ID     = stringPreferencesKey("active_card_id")
        val EMU_MODE           = stringPreferencesKey("emu_mode")
        val APP_LOCALE         = stringPreferencesKey("app_locale")
        val DEV_FORCE_EMU      = booleanPreferencesKey("dev_mode_force_emu")
        val DEV_OVERRIDE_012E_AVAILABLE = booleanPreferencesKey("dev_mode_override_012e_available")
        val PMM_ENABLED        = booleanPreferencesKey("pmm_enabled")
        val LOG_LEVEL          = intPreferencesKey("log_level")
        val THEME_EXPRESSIVE   = booleanPreferencesKey("theme_expressive")
        val PALETTE_STYLE      = stringPreferencesKey("palette_style")
        val DESIGN_SYSTEM      = stringPreferencesKey("design_system")
        val COUI_COLOR_MODE    = stringPreferencesKey("coui_color_mode")
        val COUI_MATERIAL_STYLE = stringPreferencesKey("coui_material_style")
        val MIUIX_COLOR_MODE   = stringPreferencesKey("miuix_color_mode")
        val SETUP_VERSION      = longPreferencesKey("setup_version")
        val UPDATE_GITHUB_BASE = stringPreferencesKey("update_github_base")
        val UPDATE_MIRROR_BASE = stringPreferencesKey("update_mirror_base")
        val UPDATE_CUSTOM_BASE = stringPreferencesKey("update_custom_base")
        val UPDATE_LAST_CHECK  = longPreferencesKey("update_last_check")
        val UPDATE_INTERVAL    = stringPreferencesKey("update_interval")
        val UPDATE_MODE        = stringPreferencesKey("update_mode")
        val BACKGROUND_EMU     = booleanPreferencesKey("background_emu")
    }

    val navigationMode: Flow<NavigationMode> = context.dataStore.data.map { p ->
        runCatching { NavigationMode.valueOf(p[Keys.NAV_MODE] ?: "") }
            .getOrDefault(NavigationMode.AUTO)
            .also { if (it == NavigationMode.AUTO && p[Keys.NAV_MODE] != null && p[Keys.NAV_MODE] != NavigationMode.AUTO.name) Log.w("AppDataStore", "Unknown NAV_MODE: ${p[Keys.NAV_MODE]}") }
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { p ->
        runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "") }
            .getOrDefault(ThemeMode.SYSTEM)
            .also { if (it == ThemeMode.SYSTEM && p[Keys.THEME_MODE] != null && p[Keys.THEME_MODE] != ThemeMode.SYSTEM.name) Log.w("AppDataStore", "Unknown THEME_MODE: ${p[Keys.THEME_MODE]}") }
    }

    val colorSource: Flow<ColorSource> = context.dataStore.data.map { p ->
        runCatching { ColorSource.valueOf(p[Keys.COLOR_SOURCE] ?: "") }
            .getOrDefault(ColorSource.MONET)
            .also { if (it == ColorSource.MONET && p[Keys.COLOR_SOURCE] != null && p[Keys.COLOR_SOURCE] != ColorSource.MONET.name) Log.w("AppDataStore", "Unknown COLOR_SOURCE: ${p[Keys.COLOR_SOURCE]}") }
    }

    val presetColor: Flow<Color> = context.dataStore.data.map { p ->
        Color(p[Keys.PRESET_COLOR] ?: 0xFF6750A4.toInt())
    }

    val activeCardId: Flow<String?> = context.dataStore.data.map { it[Keys.ACTIVE_CARD_ID] }

    @Deprecated("Use per-card CardEmuConfig atomic flags instead")
    val emuMode: Flow<EmuMode> = context.dataStore.data.map { p ->
        runCatching { EmuMode.valueOf(p[Keys.EMU_MODE] ?: "") }
            .getOrDefault(EmuMode.NORMAL)
            .also { if (it == EmuMode.NORMAL && p[Keys.EMU_MODE] != null && p[Keys.EMU_MODE] != EmuMode.NORMAL.name) Log.w("AppDataStore", "Unknown EMU_MODE: ${p[Keys.EMU_MODE]}") }
    }

    val appLocale: Flow<AppLocale> = context.dataStore.data.map { p ->
        val tag = p[Keys.APP_LOCALE] ?: ""
        AppLocale.entries.find { it.tag == tag } ?: detectSystemLocale()
    }

    private fun detectSystemLocale(): AppLocale {
        val locale = java.util.Locale.getDefault()
        return when (locale.language) {
            "zh" -> if (locale.country in listOf("TW", "HK", "MO")) AppLocale.ZH_TW
                    else AppLocale.ZH_CN  // includes SG, MY and any other zh variant -> simplified
            "ja" -> AppLocale.JA
            "ko" -> AppLocale.KO
            "fr" -> AppLocale.FR
            else -> AppLocale.EN_US
        }
    }

    @Deprecated("Auto-detected via HiddenApiNfcChecker")
    val devModeForceEmu: Flow<Boolean> = context.dataStore.data.map { it[Keys.DEV_FORCE_EMU] ?: false }
    val devModeOverride012eAvailable: Flow<Boolean> = context.dataStore.data.map { it[Keys.DEV_OVERRIDE_012E_AVAILABLE] ?: false }
    val themeExpressive: Flow<Boolean> = context.dataStore.data.map { it[Keys.THEME_EXPRESSIVE] ?: true }

    val designSystem: Flow<DesignSystem> = context.dataStore.data.map(::resolveDesignSystem)

    private fun resolveDesignSystem(p: Preferences): DesignSystem {
        val saved = p[Keys.DESIGN_SYSTEM]
        return when {
            saved != null -> runCatching { DesignSystem.valueOf(saved) }
                .getOrDefault(DesignSystem.MATERIAL_YOU)
            // First-run users (before OOBE completes) get a ROM-matched default;
            // existing users who already finished OOBE without touching this setting keep Material You.
            (p[Keys.SETUP_VERSION] ?: -1L) == -1L -> DesignSystem.defaultForDevice()
            else -> DesignSystem.MATERIAL_YOU
        }
    }

    /**
     * Re-opens the setup wizard on next launch. The design system the user currently sees is
     * pinned first: with no stored choice it is only implied by the setup version, and
     * resetting that would otherwise switch the app to the ROM default.
     */
    suspend fun requestSetupRerun() = context.dataStore.edit {
        if (it[Keys.DESIGN_SYSTEM] == null) it[Keys.DESIGN_SYSTEM] = resolveDesignSystem(it).name
        it[Keys.SETUP_VERSION] = -1L
    }

    val couiColorMode: Flow<CouiColorMode> = context.dataStore.data.map { p ->
        runCatching { CouiColorMode.valueOf(p[Keys.COUI_COLOR_MODE] ?: "") }
            .getOrDefault(CouiColorMode.NATIVE)
    }

    val couiMaterialStyle: Flow<CouiMaterialStyle> = context.dataStore.data.map { p ->
        runCatching { CouiMaterialStyle.valueOf(p[Keys.COUI_MATERIAL_STYLE] ?: "") }
            .getOrDefault(CouiMaterialStyle.BLUR)
    }

    val miuixColorMode: Flow<MiuixColorMode> = context.dataStore.data.map { p ->
        runCatching { MiuixColorMode.valueOf(p[Keys.MIUIX_COLOR_MODE] ?: "") }
            .getOrDefault(MiuixColorMode.NATIVE)
    }

    val paletteStyle: Flow<PaletteStyle> = context.dataStore.data.map { p ->
        val raw = p[Keys.PALETTE_STYLE]
        val parsed = parsePaletteStyle(raw)
        if (parsed == PaletteStyle.TonalSpot && raw != null && raw != "TonalSpot") {
            Log.w("AppDataStore", "Unknown PALETTE_STYLE: $raw")
        }
        parsed
    }

    val setupVersion: Flow<Long> = context.dataStore.data.map { it[Keys.SETUP_VERSION] ?: -1L }

    val updateGithubBase: Flow<String> = context.dataStore.data.map { it[Keys.UPDATE_GITHUB_BASE] ?: "" }
    val updateMirrorBase: Flow<String> = context.dataStore.data.map { it[Keys.UPDATE_MIRROR_BASE] ?: "" }
    val updateCustomBase: Flow<String> = context.dataStore.data.map { it[Keys.UPDATE_CUSTOM_BASE] ?: "" }
    val updateLastCheck: Flow<Long> = context.dataStore.data.map { it[Keys.UPDATE_LAST_CHECK] ?: 0L }
    val updateInterval: Flow<UpdateInterval> = context.dataStore.data.map { p ->
        runCatching { UpdateInterval.valueOf(p[Keys.UPDATE_INTERVAL] ?: "") }
            .getOrDefault(UpdateInterval.OFF)
    }
    val updateMode: Flow<UpdateMode> = context.dataStore.data.map { p ->
        runCatching { UpdateMode.valueOf(p[Keys.UPDATE_MODE] ?: "") }
            .getOrDefault(UpdateMode.GITHUB)
            .also { if (it == UpdateMode.GITHUB && p[Keys.UPDATE_MODE] != null && p[Keys.UPDATE_MODE] != UpdateMode.GITHUB.name) Log.w("AppDataStore", "Unknown UPDATE_MODE: ${p[Keys.UPDATE_MODE]}") }
    }

    val backgroundEmulation: Flow<Boolean> = context.dataStore.data.map { it[Keys.BACKGROUND_EMU] ?: false }

    suspend fun saveNavigationMode(m: NavigationMode) = context.dataStore.edit { it[Keys.NAV_MODE] = m.name }
    suspend fun saveThemeMode(m: ThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = m.name }
    suspend fun saveColorSource(s: ColorSource) = context.dataStore.edit { it[Keys.COLOR_SOURCE] = s.name }
    suspend fun savePresetColor(c: Int) = context.dataStore.edit { it[Keys.PRESET_COLOR] = c }

    suspend fun saveActiveCardId(id: String?) = context.dataStore.edit { p ->
        if (id == null) p.remove(Keys.ACTIVE_CARD_ID) else p[Keys.ACTIVE_CARD_ID] = id
    }

    @Deprecated("Use per-card CardEmuConfig atomic flags instead")
    suspend fun saveEmuMode(m: EmuMode) = context.dataStore.edit { it[Keys.EMU_MODE] = m.name }
    suspend fun saveAppLocale(l: AppLocale) = context.dataStore.edit { it[Keys.APP_LOCALE] = l.tag }

    val logLevel: Flow<org.cf0x.konamiku.util.LogLevel> =
        context.dataStore.data.map { p ->
            org.cf0x.konamiku.util.LogLevel.fromCode(p[Keys.LOG_LEVEL] ?: 0)
        }

    suspend fun saveLogLevel(level: org.cf0x.konamiku.util.LogLevel) {
        context.dataStore.edit { it[Keys.LOG_LEVEL] = level.code }
        org.cf0x.konamiku.system.PmmConfigProvider.writeLogLevel(context, level.code)
        org.cf0x.konamiku.util.KonamikuLog.setLevel(level)
        // The module runs in com.android.nfc, not in our package. An explicit
        // package of our own app never reaches its dynamically registered
        // receiver; address com.android.nfc instead.
        runCatching {
            context.sendBroadcast(
                android.content.Intent("org.cf0x.konamiku.ACTION_LOG_LEVEL_CHANGED")
                    .setPackage("com.android.nfc")
                    .putExtra("level", level.code)
            )
        }
    }

    val pmmEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.PMM_ENABLED] ?: true }

    suspend fun savePmmEnabled(v: Boolean) {
        context.dataStore.edit { it[Keys.PMM_ENABLED] = v }
        // Outside edit{}: that lambda runs inside DataStore's IO actor and can
        // be retried, so a side effect placed there would fire more than once
        // and could run while the write itself still failed.
        //
        // Mirror into the synchronous store as well: the Xposed module reads
        // the provider from com.android.nfc, including after our process was
        // killed and restarted, where a process-local static would reset true.
        org.cf0x.konamiku.system.PmmConfigProvider.writePersisted(context, v)
        // The module only re-reads the switch on card registration or process
        // start. Tell it immediately so the native patch flag follows the UI.
        runCatching {
            context.sendBroadcast(
                android.content.Intent("org.cf0x.konamiku.ACTION_PMM_CONFIG_CHANGED")
                    .setPackage("com.android.nfc")
            )
        }
    }

    @Deprecated("Auto-detected via HiddenApiNfcChecker")
    suspend fun saveDevModeForceEmu(v: Boolean) =
        context.dataStore.edit { it[Keys.DEV_FORCE_EMU] = v }

    suspend fun saveDevModeOverride012eAvailable(v: Boolean) =
        context.dataStore.edit { it[Keys.DEV_OVERRIDE_012E_AVAILABLE] = v }

    suspend fun saveThemeExpressive(v: Boolean) = context.dataStore.edit { it[Keys.THEME_EXPRESSIVE] = v }
    suspend fun saveDesignSystem(d: DesignSystem) = context.dataStore.edit { it[Keys.DESIGN_SYSTEM] = d.name }
    suspend fun saveDesignSystemIfUnset(d: DesignSystem) = context.dataStore.edit {
        if (it[Keys.DESIGN_SYSTEM] == null) it[Keys.DESIGN_SYSTEM] = d.name
    }
    suspend fun saveCouiColorMode(m: CouiColorMode) = context.dataStore.edit { it[Keys.COUI_COLOR_MODE] = m.name }
    suspend fun saveCouiMaterialStyle(m: CouiMaterialStyle) = context.dataStore.edit { it[Keys.COUI_MATERIAL_STYLE] = m.name }
    suspend fun saveMiuixColorMode(m: MiuixColorMode) = context.dataStore.edit { it[Keys.MIUIX_COLOR_MODE] = m.name }

    suspend fun savePaletteStyle(s: PaletteStyle) = context.dataStore.edit { it[Keys.PALETTE_STYLE] = paletteStyleKey(s) }

    private fun parsePaletteStyle(raw: String?): PaletteStyle = when (raw) {
        "TonalSpot" -> PaletteStyle.TonalSpot
        "Neutral" -> PaletteStyle.Neutral
        "Vibrant" -> PaletteStyle.Vibrant
        "Expressive" -> PaletteStyle.Expressive
        "Monochrome" -> PaletteStyle.Monochrome
        "Fidelity" -> PaletteStyle.Fidelity
        "Rainbow" -> PaletteStyle.Rainbow
        "FruitSalad" -> PaletteStyle.FruitSalad
        "Content" -> PaletteStyle.Content
        else -> PaletteStyle.TonalSpot
    }

    private fun paletteStyleKey(style: PaletteStyle): String = when (style) {
        PaletteStyle.TonalSpot -> "TonalSpot"
        PaletteStyle.Neutral -> "Neutral"
        PaletteStyle.Vibrant -> "Vibrant"
        PaletteStyle.Expressive -> "Expressive"
        PaletteStyle.Monochrome -> "Monochrome"
        PaletteStyle.Fidelity -> "Fidelity"
        PaletteStyle.Rainbow -> "Rainbow"
        PaletteStyle.FruitSalad -> "FruitSalad"
        PaletteStyle.Content -> "Content"
        else -> "TonalSpot"
    }
    suspend fun saveSetupVersion(v: Long) = context.dataStore.edit { it[Keys.SETUP_VERSION] = v }
    suspend fun saveUpdateGithubBase(v: String) = context.dataStore.edit { it[Keys.UPDATE_GITHUB_BASE] = v }
    suspend fun saveUpdateMirrorBase(v: String) = context.dataStore.edit { it[Keys.UPDATE_MIRROR_BASE] = v }
    suspend fun saveUpdateCustomBase(v: String) = context.dataStore.edit { it[Keys.UPDATE_CUSTOM_BASE] = v }
    suspend fun saveUpdateLastCheck(v: Long) = context.dataStore.edit { it[Keys.UPDATE_LAST_CHECK] = v }
    suspend fun saveUpdateInterval(v: UpdateInterval) = context.dataStore.edit { it[Keys.UPDATE_INTERVAL] = v.name }
    suspend fun saveUpdateMode(v: UpdateMode) = context.dataStore.edit { it[Keys.UPDATE_MODE] = v.name }

    suspend fun saveBackgroundEmulation(v: Boolean) =
        context.dataStore.edit { it[Keys.BACKGROUND_EMU] = v }
}
