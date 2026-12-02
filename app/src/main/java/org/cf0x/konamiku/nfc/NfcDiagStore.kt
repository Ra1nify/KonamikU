package org.cf0x.konamiku.nfc

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FelicaFrameDiag(
    val timestamp: String,
    val command: String,
    val blocks: List<Int>,
    val responded: Boolean
)

/**
 * In-memory diagnostic store for recent HCE-F frame traffic and NCI PMm TLV snapshots.
 * Updated by [EmuCard] and [org.cf0x.konamiku.xposed.NfcHookReceiver] without disk I/O.
 */
object NfcDiagStore {

    private const val MAX_FRAMES = 5
    private val _frames = MutableStateFlow<List<FelicaFrameDiag>>(emptyList())
    val frames: StateFlow<List<FelicaFrameDiag>> = _frames.asStateFlow()

    private val _tlvSnapshot = MutableStateFlow<String?>(null)
    val tlvSnapshot: StateFlow<String?> = _tlvSnapshot.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun recordFrame(command: String, blocks: List<Int>, responded: Boolean) {
        val entry = FelicaFrameDiag(
            timestamp = synchronized(timeFormat) { timeFormat.format(Date()) },
            command = command,
            blocks = blocks,
            responded = responded
        )
        _frames.value = (listOf(entry) + _frames.value).take(MAX_FRAMES)
    }

    fun updateTlvSnapshot(snapshot: String?) {
        if (!snapshot.isNullOrBlank()) {
            _tlvSnapshot.value = snapshot
        }
    }

    fun clear() {
        _frames.value = emptyList()
        _tlvSnapshot.value = null
    }
}
