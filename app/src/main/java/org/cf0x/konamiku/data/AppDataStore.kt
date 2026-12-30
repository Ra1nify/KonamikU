package org.cf0x.konamiku.data

import android.content.Context
import org.cf0x.konamiku.util.KonamikuLog as Log
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.cf0x.konamiku.R
import org.cf0x.konamiku.util.ignore

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class NavigationMode { AUTO, BOTTOM, RAIL }
enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class ColorSource { MONET, PRESET, CUSTOM }
enum class DesignSystem { MATERIAL_YOU_EXPRESSIVE, COUI }
enum class CouiColorMode { NATIVE, ACCENT }
enum class CouiMaterialStyle { SOLID, BLUR, GLASS }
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
        ZH_HK  -> java.util.Locale.forLanguageTag("zh-HK")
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

/** Appearance settings the app theme is built from. */
data class ThemeConfig(
    val themeMode: ThemeMode,
    val colorSource: ColorSource,
    val presetColor: Color,
    val paletteStyle: PaletteStyle,
    val paletteSpecVersion: ColorSpec.SpecVersion,
    val designSystem: DesignSystem,
    val couiColorMode: CouiColorMode,
    val couiMaterialStyle: CouiMaterialStyle,
)

/**
 * Monet palette selection exposed by KonamikU: a spec version plus a style
 * that is valid for that spec. CMF only exists under SPEC_2026, so it is the
 * sole style offered there; the other specs offer every non-CMF style in
 * MaterialKolor's picker order ([PaletteStyle.KnownStyles]).
 */
internal fun canonicalPaletteStyleForSpec(spec: ColorSpec.SpecVersion): PaletteStyle = when (spec) {
    ColorSpec.SpecVersion.SPEC_2021 -> PaletteStyle.TonalSpot
    ColorSpec.SpecVersion.SPEC_2025 -> PaletteStyle.Expressive
    ColorSpec.SpecVersion.SPEC_2026 -> PaletteStyle.Cmf()
}

internal fun paletteStylesForSpec(spec: ColorSpec.SpecVersion): List<PaletteStyle> =
    if (spec == ColorSpec.SpecVersion.SPEC_2026) {
        listOf(PaletteStyle.Cmf())
    } else {
        PaletteStyle.KnownStyles.filterNot { it is PaletteStyle.Cmf }
    }

internal fun validatedPalettePair(
    style: PaletteStyle,
    spec: ColorSpec.SpecVersion
): Pair<PaletteStyle, ColorSpec.SpecVersion> = when {
    spec == ColorSpec.SpecVersion.SPEC_2026 ->
        PaletteStyle.Cmf((style as? PaletteStyle.Cmf)?.tertiarySeedColor) to spec
    style is PaletteStyle.Cmf ->
        canonicalPaletteStyleForSpec(spec) to spec
    else ->
        style to spec
}

internal const val MAX_RECENT_CARDS = 3

internal fun parseRecentCardIds(raw: String?): List<String> =
    raw.orEmpty()
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(MAX_RECENT_CARDS)

internal fun pushRecentCardId(
    current: List<String>,
    cardId: String,
    maxCount: Int = MAX_RECENT_CARDS
): List<String> {
    val clean = cardId.trim()
    if (clean.isEmpty()) return current.take(maxCount)
    return (listOf(clean) + current.filterNot { it == clean }).take(maxCount)
}

class AppDataStore(private val context: Context) {

    private object Keys {
        val NAV_MODE           = stringPreferencesKey("navigation_mode")
        val THEME_MODE         = stringPreferencesKey("theme_mode")
        val COLOR_SOURCE       = stringPreferencesKey("color_source")
        val PRESET_COLOR       = intPreferencesKey("preset_color")
        val ACTIVE_CARD_ID     = stringPreferencesKey("active_card_id")
        val RECENT_CARD_IDS    = stringPreferencesKey("recent_card_ids")
        val EMU_MODE           = stringPreferencesKey("emu_mode")
        val APP_LOCALE         = stringPreferencesKey("app_locale")
        val DEV_FORCE_EMU      = booleanPreferencesKey("dev_mode_force_emu")
        val DEV_OVERRIDE_012E_AVAILABLE = booleanPreferencesKey("dev_mode_override_012e_available")
        val PMM_ENABLED        = booleanPreferencesKey("pmm_enabled")
        val LOG_LEVEL          = intPreferencesKey("log_level")
        val PALETTE_STYLE      = stringPreferencesKey("palette_style")
        val PALETTE_SPEC_VERSION = stringPreferencesKey("palette_spec_version")
        val DESIGN_SYSTEM      = stringPreferencesKey("design_system")
        val COUI_COLOR_MODE    = stringPreferencesKey("coui_color_mode")
        val COUI_MATERIAL_STYLE = stringPreferencesKey("coui_material_style")
        val SETUP_VERSION      = longPreferencesKey("setup_version")
        val UPDATE_GITHUB_BASE = stringPreferencesKey("update_github_base")
        val UPDATE_MIRROR_BASE = stringPreferencesKey("update_mirror_base")
        val UPDATE_CUSTOM_BASE = stringPreferencesKey("update_custom_base")
        val UPDATE_LAST_CHECK  = longPreferencesKey("update_last_check")
        val UPDATE_INTERVAL    = stringPreferencesKey("update_interval")
        val UPDATE_MODE        = stringPreferencesKey("update_mode")
    }

    val navigationMode: Flow<NavigationMode> = context.dataStore.data.map { p ->
        runCatching { NavigationMode.valueOf(p[Keys.NAV_MODE] ?: "") }
            .getOrDefault(NavigationMode.AUTO)
            .also { if (it == NavigationMode.AUTO && p[Keys.NAV_MODE] != null && p[Keys.NAV_MODE] != NavigationMode.AUTO.name) Log.w("AppDataStore", "Unknown NAV_MODE: ${p[Keys.NAV_MODE]}") }
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { it.themeMode() }

    val colorSource: Flow<ColorSource> = context.dataStore.data.map { it.colorSource() }

    val presetColor: Flow<Color> = context.dataStore.data.map { it.presetColor() }

    val activeCardId: Flow<String?> = context.dataStore.data.map { it[Keys.ACTIVE_CARD_ID] }

    val recentCardIds: Flow<List<String>> = context.dataStore.data.map { p ->
        parseRecentCardIds(p[Keys.RECENT_CARD_IDS])
    }

    @Deprecated("Use per-card CardEmuConfig atomic flags instead")
    @Suppress("DEPRECATION")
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

    val designSystem: Flow<DesignSystem> = context.dataStore.data.map { it.designSystem() }

    val couiColorMode: Flow<CouiColorMode> = context.dataStore.data.map { it.couiColorMode() }

    val couiMaterialStyle: Flow<CouiMaterialStyle> = context.dataStore.data.map { it.couiMaterialStyle() }

    val paletteStyle: Flow<PaletteStyle> = context.dataStore.data.map { it.palettePair().first }

    val paletteSpecVersion: Flow<ColorSpec.SpecVersion> =
        context.dataStore.data.map { it.palettePair().second }

    /**
     * All appearance settings from one read of the store, so the first value already holds
     * every stored setting; separate flows can deliver their first values in different frames.
     */
    val themeConfig: Flow<ThemeConfig> = context.dataStore.data.map { p ->
        val palette = p.palettePair()
        ThemeConfig(
            themeMode = p.themeMode(),
            colorSource = p.colorSource(),
            presetColor = p.presetColor(),
            paletteStyle = palette.first,
            paletteSpecVersion = palette.second,
            designSystem = p.designSystem(),
            couiColorMode = p.couiColorMode(),
            couiMaterialStyle = p.couiMaterialStyle(),
        )
    }

    private fun Preferences.themeMode(): ThemeMode =
        runCatching { ThemeMode.valueOf(this[Keys.THEME_MODE] ?: "") }
            .getOrDefault(ThemeMode.SYSTEM)
            .also { if (it == ThemeMode.SYSTEM && this[Keys.THEME_MODE] != null && this[Keys.THEME_MODE] != ThemeMode.SYSTEM.name) Log.w("AppDataStore", "Unknown THEME_MODE: ${this[Keys.THEME_MODE]}") }

    private fun Preferences.colorSource(): ColorSource =
        runCatching { ColorSource.valueOf(this[Keys.COLOR_SOURCE] ?: "") }
            .getOrDefault(ColorSource.MONET)
            .also { if (it == ColorSource.MONET && this[Keys.COLOR_SOURCE] != null && this[Keys.COLOR_SOURCE] != ColorSource.MONET.name) Log.w("AppDataStore", "Unknown COLOR_SOURCE: ${this[Keys.COLOR_SOURCE]}") }

    private fun Preferences.presetColor(): Color = Color(this[Keys.PRESET_COLOR] ?: 0xFF6750A4.toInt())

    private fun Preferences.designSystem(): DesignSystem {
        val raw = this[Keys.DESIGN_SYSTEM]
        return runCatching { DesignSystem.valueOf(raw ?: "") }
            .getOrElse {
                if (raw != null) {
                    Log.w("AppDataStore", "Unknown DESIGN_SYSTEM: $raw, falling back to MATERIAL_YOU_EXPRESSIVE")
                }
                DesignSystem.MATERIAL_YOU_EXPRESSIVE
            }
    }

    private fun Preferences.couiColorMode(): CouiColorMode =
        runCatching { CouiColorMode.valueOf(this[Keys.COUI_COLOR_MODE] ?: "") }
            .getOrDefault(CouiColorMode.NATIVE)

    private fun Preferences.couiMaterialStyle(): CouiMaterialStyle =
        runCatching { CouiMaterialStyle.valueOf(this[Keys.COUI_MATERIAL_STYLE] ?: "") }
            .getOrDefault(CouiMaterialStyle.BLUR)

    private fun Preferences.palettePair(): Pair<PaletteStyle, ColorSpec.SpecVersion> {
        val parsedStyle = this[Keys.PALETTE_STYLE]?.let { PaletteStyle.parseOrNull(it) }
        val parsedSpec = this[Keys.PALETTE_SPEC_VERSION]?.let { raw ->
            runCatching { ColorSpec.SpecVersion.valueOf(raw) }.getOrNull()
        }
        if (this[Keys.PALETTE_STYLE] != null && parsedStyle == null) {
            Log.w("AppDataStore", "Unknown PALETTE_STYLE: ${this[Keys.PALETTE_STYLE]}")
        }
        if (this[Keys.PALETTE_SPEC_VERSION] != null && parsedSpec == null) {
            Log.w("AppDataStore", "Unknown PALETTE_SPEC_VERSION: ${this[Keys.PALETTE_SPEC_VERSION]}")
        }
        return when {
            parsedStyle != null && parsedSpec != null ->
                validatedPalettePair(parsedStyle, parsedSpec)
            parsedStyle != null ->
                // Legacy stores only carried a style. Infer its canonical spec:
                // TonalSpot was paired with 2021, CMF with 2026, and everything
                // else (including the former Expressive restriction) with 2025.
                validatedPalettePair(parsedStyle, canonicalSpecForStyle(parsedStyle))
            parsedSpec != null ->
                validatedPalettePair(canonicalPaletteStyleForSpec(parsedSpec), parsedSpec)
            else ->
                PaletteStyle.Expressive to ColorSpec.SpecVersion.SPEC_2025
        }
    }

    private fun canonicalSpecForStyle(style: PaletteStyle): ColorSpec.SpecVersion = when (style) {
        PaletteStyle.TonalSpot -> ColorSpec.SpecVersion.SPEC_2021
        is PaletteStyle.Cmf -> ColorSpec.SpecVersion.SPEC_2026
        else -> ColorSpec.SpecVersion.SPEC_2025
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

    suspend fun saveNavigationMode(m: NavigationMode) = context.dataStore.edit { it[Keys.NAV_MODE] = m.name }
    suspend fun saveThemeMode(m: ThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = m.name }
    suspend fun saveColorSource(s: ColorSource) = context.dataStore.edit { it[Keys.COLOR_SOURCE] = s.name }
    suspend fun savePresetColor(c: Int) = context.dataStore.edit { it[Keys.PRESET_COLOR] = c }

    suspend fun saveActiveCardId(id: String?) = context.dataStore.edit { p ->
        if (id == null) p.remove(Keys.ACTIVE_CARD_ID) else p[Keys.ACTIVE_CARD_ID] = id
    }

    /** Records [cardId] as the most recently used card (deduplicated, capped at [maxCount]). */
    suspend fun recordRecentCardId(cardId: String, maxCount: Int = MAX_RECENT_CARDS): List<String> {
        var updated: List<String> = emptyList()
        context.dataStore.edit { p ->
            updated = pushRecentCardId(parseRecentCardIds(p[Keys.RECENT_CARD_IDS]), cardId, maxCount)
            p[Keys.RECENT_CARD_IDS] = updated.joinToString(",")
        }
        return updated
    }

    /** Removes any recent card IDs that no longer exist in [validIds]. */
    suspend fun pruneRecentCardIds(validIds: Set<String>): List<String> {
        var updated: List<String> = emptyList()
        context.dataStore.edit { p ->
            val current = parseRecentCardIds(p[Keys.RECENT_CARD_IDS])
            updated = current.filter { it in validIds }
            if (updated != current) {
                if (updated.isEmpty()) p.remove(Keys.RECENT_CARD_IDS)
                else p[Keys.RECENT_CARD_IDS] = updated.joinToString(",")
            }
        }
        return updated
    }

    @Deprecated("Use per-card CardEmuConfig atomic flags instead")
    @Suppress("DEPRECATION")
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
        }.ignore()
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
        }.ignore()
    }

    @Deprecated("Auto-detected via HiddenApiNfcChecker")
    suspend fun saveDevModeForceEmu(v: Boolean) =
        context.dataStore.edit { it[Keys.DEV_FORCE_EMU] = v }

    suspend fun saveDevModeOverride012eAvailable(v: Boolean) =
        context.dataStore.edit { it[Keys.DEV_OVERRIDE_012E_AVAILABLE] = v }

    suspend fun saveDesignSystem(d: DesignSystem) = context.dataStore.edit { it[Keys.DESIGN_SYSTEM] = d.name }
    suspend fun saveCouiColorMode(m: CouiColorMode) = context.dataStore.edit { it[Keys.COUI_COLOR_MODE] = m.name }
    suspend fun saveCouiMaterialStyle(m: CouiMaterialStyle) = context.dataStore.edit { it[Keys.COUI_MATERIAL_STYLE] = m.name }

    suspend fun savePaletteSelection(style: PaletteStyle, spec: ColorSpec.SpecVersion) {
        val validated = validatedPalettePair(style, spec)
        context.dataStore.edit { prefs ->
            prefs[Keys.PALETTE_STYLE] = paletteStyleKey(validated.first)
            prefs[Keys.PALETTE_SPEC_VERSION] = validated.second.name
        }
    }

    private fun paletteStyleKey(style: PaletteStyle): String =
        if (style is PaletteStyle.Cmf) style.toString() else style.name
    suspend fun saveSetupVersion(v: Long) = context.dataStore.edit { it[Keys.SETUP_VERSION] = v }
    suspend fun saveUpdateGithubBase(v: String) = context.dataStore.edit { it[Keys.UPDATE_GITHUB_BASE] = v }
    suspend fun saveUpdateMirrorBase(v: String) = context.dataStore.edit { it[Keys.UPDATE_MIRROR_BASE] = v }
    suspend fun saveUpdateCustomBase(v: String) = context.dataStore.edit { it[Keys.UPDATE_CUSTOM_BASE] = v }
    suspend fun saveUpdateLastCheck(v: Long) = context.dataStore.edit { it[Keys.UPDATE_LAST_CHECK] = v }
    suspend fun saveUpdateInterval(v: UpdateInterval) = context.dataStore.edit { it[Keys.UPDATE_INTERVAL] = v.name }
    suspend fun saveUpdateMode(v: UpdateMode) = context.dataStore.edit { it[Keys.UPDATE_MODE] = v.name }
}
