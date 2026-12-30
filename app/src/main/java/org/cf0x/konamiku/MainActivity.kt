package org.cf0x.konamiku
import org.cf0x.konamiku.util.KonamikuLog as Log

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.content.res.Configuration
import android.nfc.cardemulation.NfcFCardEmulation
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.AppLocale
import org.cf0x.konamiku.nfc.EmuCard
import org.cf0x.konamiku.nfc.FelicaListenOnly
import org.cf0x.konamiku.system.UpdateDownloadService
import org.cf0x.konamiku.ui.layout.MainLayout
import org.cf0x.konamiku.ui.theme.KonamikuTheme
import org.cf0x.konamiku.util.ignore

class MainActivity : ComponentActivity() {

    private lateinit var dataStore: AppDataStore
    private var nfcAdapter: NfcAdapter? = null
    private var nfcForegroundIntent: PendingIntent? = null
    private var nfcForegroundFilters: Array<IntentFilter>? = null
    /** Serializes resume emulation handling so an old stop cannot land after a new start. */
    private var lifecycleJob: Job? = null

    private val _autoActivateRequest = MutableStateFlow<Pair<String, Long>?>(null)
    val autoActivateRequest: StateFlow<Pair<String, Long>?> = _autoActivateRequest.asStateFlow()

    fun consumeAutoActivateRequest(nonce: Long) {
        if (_autoActivateRequest.value?.second == nonce) {
            _autoActivateRequest.value = null
        }
    }

    // API 37 deprecated ACTION_TAG_DISCOVERED in favor of TECH/NDEF_DISCOVERED.
    // Keep the legacy action for foreground wildcard dispatch and older platforms.
    @Suppress("DEPRECATION")
    private val tagDiscoveredAction: String = NfcAdapter.ACTION_TAG_DISCOVERED

    /** The PendingIntent used for foreground NFC dispatch. */
    fun resumeForegroundDispatch() {
        nfcAdapter?.let { adapter ->
            runCatching {
                adapter.enableForegroundDispatch(
                    this,
                    nfcForegroundIntent,
                    nfcForegroundFilters,
                    null
                )
            }.ignore()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Installed before super.onCreate: it swaps in Theme.Konamiku via
        // postSplashScreenTheme once the splash is dismissed.
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        WindowCompat.enableEdgeToEdge(window)
        val lightSystemBars = (resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_YES
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = lightSystemBars
            isAppearanceLightNavigationBars = lightSystemBars
        }

        // Keep the splash until the window has laid out and the stored appearance settings
        // have been read, so a cold start never flashes a blank frame or a different theme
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
        nfcForegroundFilters = arrayOf(IntentFilter(tagDiscoveredAction))

        setContent {
            val theme = dataStore.themeConfig.collectAsState(initial = null).value
                ?: return@setContent
            SideEffect { themeReady = true }

            KonamikuTheme(
                themeMode     = theme.themeMode,
                colorSource   = theme.colorSource,
                seedColor     = theme.presetColor,
                paletteStyle  = theme.paletteStyle,
                paletteSpecVersion = theme.paletteSpecVersion,
                designSystem  = theme.designSystem,
                couiColorMode = theme.couiColorMode,
                couiMaterialStyle = theme.couiMaterialStyle,
            ) {
                MainLayout(dataStore = dataStore)
            }
        }

        handleIncomingIntent(intent)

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
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val autoCardId = intent?.getStringExtra(EmuCard.EXTRA_AUTO_ACTIVATE)
        if (!autoCardId.isNullOrBlank()) {
            intent.removeExtra(EmuCard.EXTRA_AUTO_ACTIVATE)
            _autoActivateRequest.value = autoCardId to System.nanoTime()
        }
        handleNfcIntent(intent)
    }

    private fun handleNfcIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (action in listOf(tagDiscoveredAction, NfcAdapter.ACTION_TECH_DISCOVERED, NfcAdapter.ACTION_NDEF_DISCOVERED)) {
            val tag = IntentCompat.getParcelableExtra(intent, NfcAdapter.EXTRA_TAG, Tag::class.java)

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
            }.ignore()
        }

        // Update failures prefer the in-app dialog; the notification is only
        // used as a fallback while no Activity is visible.
        UpdateDownloadService.setUiVisible(true)
        // Returning from the unknown-sources permission screen: resume a
        // pending normal install automatically once permission is granted.
        UpdateDownloadService.onUiResumed(this)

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
            }.ignore()
        }
    }

    override fun onPause() {
        super.onPause()
        UpdateDownloadService.setUiVisible(false)

        runCatching { nfcAdapter?.disableForegroundDispatch(this) }.ignore()
        runCatching { nfcAdapter?.disableReaderMode(this) }.ignore()
    }

}
