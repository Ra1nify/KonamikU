package org.cf0x.konamiku
import org.cf0x.konamiku.util.KonamikuLog as Log

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.cardemulation.NfcFCardEmulation
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.materialkolor.PaletteStyle
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.AppLocale
import org.cf0x.konamiku.data.ColorSource
import org.cf0x.konamiku.data.CouiColorMode
import org.cf0x.konamiku.data.CouiMaterialStyle
import org.cf0x.konamiku.data.MiuixColorMode
import org.cf0x.konamiku.data.ThemeMode
import org.cf0x.konamiku.nfc.FelicaListenOnly
import org.cf0x.konamiku.notification.LiveUpdateManager
import org.cf0x.konamiku.system.UpdateDownloadService
import org.cf0x.konamiku.ui.layout.MainLayout
import org.cf0x.konamiku.ui.theme.KonamikuTheme

class MainActivity : ComponentActivity() {

    private lateinit var dataStore: AppDataStore
    private var nfcAdapter: NfcAdapter? = null
    private var nfcForegroundIntent: PendingIntent? = null
    private var nfcForegroundFilters: Array<IntentFilter>? = null
    /** Serializes pause/resume emulation handling so an old stop cannot land after a new start. */
    private var lifecycleJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        // Installed before super.onCreate: it swaps in Theme.Konamiku via
        // postSplashScreenTheme once the splash is dismissed.
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Keep the splash until the window has laid out and the stored design system has
        // been read, so a cold start never flashes a blank frame or a different theme
        // between the splash icon and the Compose UI.
        var firstFrameDrawn = false
        var themeReady = false
        splash.setKeepOnScreenCondition { !firstFrameDrawn || !themeReady }
        window.decorView.post { firstFrameDrawn = true }

        dataStore    = AppDataStore(applicationContext)
        nfcAdapter   = NfcAdapter.getDefaultAdapter(this)

        nfcForegroundIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_MUTABLE
        )
        nfcForegroundFilters = arrayOf(IntentFilter(NfcAdapter.ACTION_TAG_DISCOVERED))

        setContent {
            val themeMode       by dataStore.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val colorSource     by dataStore.colorSource.collectAsState(initial = ColorSource.MONET)
            val presetColor     by dataStore.presetColor.collectAsState(initial = Color(0xFF6750A4))
            val themeExpressive by dataStore.themeExpressive.collectAsState(initial = true)
            val paletteStyle    by dataStore.paletteStyle.collectAsState(initial = PaletteStyle.TonalSpot)
            val storedDesignSystem by dataStore.designSystem.collectAsState(initial = null)
            val couiColorMode   by dataStore.couiColorMode.collectAsState(initial = CouiColorMode.NATIVE)
            val couiMaterialStyle by dataStore.couiMaterialStyle.collectAsState(initial = CouiMaterialStyle.BLUR)
            val miuixColorMode  by dataStore.miuixColorMode.collectAsState(initial = MiuixColorMode.NATIVE)
            val designSystem = storedDesignSystem ?: return@setContent
            SideEffect { themeReady = true }

            KonamikuTheme(
                themeMode     = themeMode,
                colorSource   = colorSource,
                seedColor     = presetColor,
                isExpressive  = themeExpressive,
                paletteStyle  = paletteStyle,
                designSystem  = designSystem,
                couiColorMode = couiColorMode,
                couiMaterialStyle = couiMaterialStyle,
                miuixColorMode = miuixColorMode,
            ) {
                MainLayout(dataStore = dataStore)
            }
        }

        handleNfcIntent(intent)

        // While a card is active, answer NFC-F only, so a reader polling A and F cannot pick
        // the phone's HCE ISO-DEP instead of the FeliCa card. See FelicaListenOnly.
        lifecycleScope.launch {
            dataStore.activeCardId.map { it != null }.distinctUntilChanged().collect { active ->
                FelicaListenOnly.setCardActive(this@MainActivity, active)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNfcIntent(intent)
    }

    private fun handleNfcIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (action in listOf(NfcAdapter.ACTION_TAG_DISCOVERED, NfcAdapter.ACTION_TECH_DISCOVERED, NfcAdapter.ACTION_NDEF_DISCOVERED)) {
            val tag = if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
            }

            tag?.let {
                val idm = it.id.joinToString("") { byte -> "%02X".format(byte) }
                Toast.makeText(this, getString(R.string.toast_idm_scanned, idm), Toast.LENGTH_SHORT).show()
                setIntent(Intent())
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Keep NFC routing in this app while it is in the foreground.
        nfcAdapter?.let { adapter ->
            runCatching {
                adapter.enableForegroundDispatch(
                    this,
                    nfcForegroundIntent,
                    nfcForegroundFilters,
                    null
                )
            }
        }

        // Update failures prefer the in-app dialog; the notification is only
        // used as a fallback while no Activity is visible.
        UpdateDownloadService.setUiVisible(true)

        // Returning from the background: the platform disables the HCE-F
        // foreground service when the app leaves the foreground, even when
        // "background emulation" is on. Restore it from the already-registered
        // NFCID2/System Code rather than leaving a card that looks active but
        // never answers.
        lifecycleJob?.cancel()
        lifecycleJob = lifecycleScope.launch {
            if (lifecycle.currentState != Lifecycle.State.RESUMED) return@launch
            if (dataStore.activeCardId.first() == null) return@launch
            runCatching {
                nfcAdapter?.let { adapter ->
                    val ok = NfcFCardEmulation.getInstance(adapter)?.enableService(
                        this@MainActivity,
                        ComponentName(this@MainActivity, org.cf0x.konamiku.nfc.EmuCard::class.java)
                    )
                    Log.d("KonamikU", "Re-enable HCE-F on resume: ok=$ok")
                }
            }.onFailure { Log.w("KonamikU", "Re-enable HCE-F on resume failed: ${it.message}") }
        }

        if (Build.VERSION.SDK_INT >= 33) {
            runCatching {
                val lm = getSystemService(android.app.LocaleManager::class.java) ?: return@runCatching
                val sysTags = lm.applicationLocales.toLanguageTags()
                if (sysTags.isNotBlank()) {
                    val matched = AppLocale.fromSystemTag(sysTags)
                    // DataStore writes hit the disk; keep them off the main
                    // thread. Nothing here needs the result synchronously.
                    if (matched != null) lifecycleScope.launch { dataStore.saveAppLocale(matched) }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        UpdateDownloadService.setUiVisible(false)

        // Both reads below need the value before deciding, so they stay in one
        // coroutine instead of blocking the main thread. onPause runs on every
        // app switch, and a DataStore first read parses a file - doing that
        // synchronously was a recurring source of jank and, with anything else
        // blocking the looper at the same time, ANR risk.
        lifecycleJob?.cancel()
        lifecycleJob = lifecycleScope.launch {
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return@launch
            val backgroundEmu = dataStore.backgroundEmulation.first()
            if (!backgroundEmu) {
                stopEmulation()
            }
        }

        runCatching { nfcAdapter?.disableForegroundDispatch(this) }
        runCatching { nfcAdapter?.disableReaderMode(this) }
    }

    /** Disables HCE-F routing, clears active card state, and cancels notification. */
    private suspend fun stopEmulation() {
        val activeId = dataStore.activeCardId.first() ?: return

        runCatching {
            nfcAdapter?.let { NfcFCardEmulation.getInstance(it) }?.disableService(this)
        }
        dataStore.saveActiveCardId(null)
        org.cf0x.konamiku.nfc.EmuCard.invalidateCard()
        LiveUpdateManager.cancel(this)
    }
}
