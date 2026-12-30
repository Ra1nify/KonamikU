package org.cf0x.konamiku.nfc

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

data class FelicaFrameDiag(
    val id: Long = 0L,
    val timestamp: String,
    val command: String,
    val serviceCodes: List<Int> = emptyList(),
    val blocks: List<Int> = emptyList(),
    val responded: Boolean,
    val rxHex: String? = null,
    val txHex: String? = null,
    val note: String? = null
)

/**
 * Parses little-endian 2-byte FeliCa service codes from a 0x06 Read or 0x08 Write frame.
 * Returns empty list if the frame is truncated before the service list ends.
 */
internal fun parseFelicaServiceCodes(cmd: ByteArray): List<Int> {
    if (cmd.size < 12) return emptyList()
    val count = cmd[10].toInt() and 0xFF
    val end = 11 + count * 2
    if (end > cmd.size) return emptyList()
    return List(count) { i ->
        val lo = cmd[11 + i * 2].toInt() and 0xFF
        val hi = cmd[11 + i * 2 + 1].toInt() and 0xFF
        (hi shl 8) or lo
    }
}

internal fun bytesToHex(bytes: ByteArray): String =
    bytes.joinToString("") { "%02X".format(it) }

/**
 * In-memory diagnostic store for recent HCE-F frame traffic and NCI PMm TLV snapshots.
 * Updated by [EmuCard] and [org.cf0x.konamiku.xposed.NfcHookReceiver] without disk I/O.
 */
object NfcDiagStore {

    private const val MAX_FRAMES = 30
    private val seq = AtomicLong(0L)
    private val _frames = MutableStateFlow<List<FelicaFrameDiag>>(emptyList())
    val frames: StateFlow<List<FelicaFrameDiag>> = _frames.asStateFlow()

    private val _tlvSnapshot = MutableStateFlow<String?>(null)
    val tlvSnapshot: StateFlow<String?> = _tlvSnapshot.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    fun recordFrame(
        command: String,
        blocks: List<Int> = emptyList(),
        responded: Boolean,
        serviceCodes: List<Int> = emptyList(),
        rxHex: String? = null,
        txHex: String? = null,
        note: String? = null
    ) {
        val entry = FelicaFrameDiag(
            id = seq.incrementAndGet(),
            timestamp = synchronized(timeFormat) { timeFormat.format(Date()) },
            command = command,
            serviceCodes = serviceCodes,
            blocks = blocks,
            responded = responded,
            rxHex = rxHex,
            txHex = txHex,
            note = note
        )
        _frames.value = (listOf(entry) + _frames.value).take(MAX_FRAMES)
    }

    fun recordDeactivated(reason: Int) {
        val reasonLabel = when (reason) {
            0 -> "LINK_LOSS"
            1 -> "DESELECTED"
            else -> "REASON_$reason"
        }
        recordFrame(
            command = "Deactivated",
            responded = false,
            note = reasonLabel
        )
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

    fun formatDiagnosticReport(
        tlvSnapshot: String?,
        frames: List<FelicaFrameDiag>
    ): String = buildString {
        appendLine("NCI PMm TLV: ${tlvSnapshot ?: "(none)"}")
        appendLine("Frames (${frames.size}):")
        if (frames.isEmpty()) {
            appendLine("  (none)")
        } else {
            frames.forEach { f ->
                val svcText = if (f.serviceCodes.isEmpty()) "" else
                    " svc=[${f.serviceCodes.joinToString(",") { "0x%04X".format(it) }}]"
                val blkText = if (f.blocks.isEmpty()) "" else
                    " blk=[${f.blocks.joinToString(",") { "0x%02X".format(it) }}]"
                val status = f.note ?: if (f.responded) "OK" else "NO_RESP"
                appendLine("- ${f.timestamp} ${f.command}$svcText$blkText ($status)")
                if (!f.rxHex.isNullOrEmpty()) appendLine("    RX: ${f.rxHex}")
                if (!f.txHex.isNullOrEmpty()) appendLine("    TX: ${f.txHex}")
            }
        }
    }.trimEnd()
}
