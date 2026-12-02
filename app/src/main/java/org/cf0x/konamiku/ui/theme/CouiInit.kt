package org.cf0x.konamiku.ui.theme

import com.itos.coui.material3.CouiMaterial3Style
import com.itos.coui.theme.Coui
import org.cf0x.konamiku.util.KonamikuLog as Log

/** Process-wide idempotent COUI initialization. */
internal object CouiInit {

    private const val TAG = "KonamikU-CouiInit"

    @Volatile
    private var done = false

    fun ensure() {
        if (done) return
        synchronized(this) {
            if (done) return
            done = true
            runCatching { Coui.initialize(CouiMaterial3Style(useHctColors = true)) }
                .onFailure { t -> Log.w(TAG, "Coui init failed: ${t.message}") }
        }
    }
}
