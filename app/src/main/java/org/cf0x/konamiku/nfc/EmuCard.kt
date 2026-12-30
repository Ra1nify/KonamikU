package org.cf0x.konamiku.nfc

import android.content.Intent
import android.nfc.cardemulation.HostNfcFService
import android.os.Bundle
import org.cf0x.konamiku.util.KonamikuLog as Log
import org.cf0x.konamiku.util.ignore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.loadActiveCard
import org.cf0x.konamiku.notification.LiveUpdateManager
import org.cf0x.konamiku.notification.NfcActionActivity
import org.cf0x.konamiku.notification.ScanReceiver

class EmuCard : HostNfcFService() {

    companion object {
        private const val TAG = "KonamikU-EmuCard"
        const val EXTRA_AUTO_ACTIVATE = "org.cf0x.konamiku.EXTRA_AUTO_ACTIVATE"

        /**
         * Bumped whenever the active card or emulation mode changes.
         *
         * The system keeps a HostNfcFService instance alive for as long as the
         * HCE-F route is registered, so loading the card once in onCreate()
         * left the service answering with a stale IDm and stale block data
         * after every switch - the reader would match on the new nfcid2 but
         * reject the IDm inside the response. A counter is cheaper than
         * re-reading DataStore on every packet, which matters because the
         * FeliCa interaction window is only a few hundred milliseconds.
         */
        @Volatile
        private var cardGeneration: Int = 0

        /** Called by the switch paths so the running service reloads. */
        fun invalidateCard() {
            cardGeneration++
        }
    }

    @Volatile
    private var felicaCard: FelicaCard? = null

    /** Generation the cached [felicaCard] was built from. */
    @Volatile
    private var loadedGeneration: Int = -1

    /** Set when at least one FeliCa read/write succeeded in the current RF field. */
    @Volatile
    private var scannedInCurrentField: Boolean = false

    /**
     * Serialises reloads so a background prefetch cannot race the first
     * packet, and so two invalidations collapse into one read.
     */
    private val reloadLock = Mutex()

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // The service is recreated by every disable/enable cycle. Loading the
        // card asynchronously left the new instance with felicaCard == null,
        // and the first reader frame after a switch was answered with null
        // (a timeout). A DataStore read plus the small template parse is far
        // cheaper than one FeliCa response window, so warm it before the
        // service is bound.
        runBlocking(Dispatchers.IO) { reloadCard() }
    }

    override fun processNfcFPacket(commandPacket: ByteArray, extras: Bundle?): ByteArray? {
        // A switch happened since the last packet: kick off a reload but answer
        // this frame from the cached card. processNfcFPacket is a synchronous
        // binder callback with a few hundred milliseconds of budget, so it must
        // never wait on disk. Answering one frame with the previous card is
        // strictly better than a timeout, and the next frame is already correct.
        if (loadedGeneration != cardGeneration) {
            serviceScope.launch { reloadCard() }
        }

        val card = felicaCard ?: return null

        // Pass-through mode: let the real NFC controller handle commands.
        if (!card.config.isFelicaResponse) {
            val cmdHex = if (commandPacket.size > 1) "0x%02X".format(commandPacket[1].toInt() and 0xFF) else "?"
            NfcDiagStore.recordFrame(
                command = cmdHex,
                responded = false,
                rxHex = bytesToHex(commandPacket),
                note = "Pass-through"
            )
            Log.i("KonamikU-Event", "KM_EVENT:HCEF_RX cmd=$cmdHex responded=false")
            return null
        }

        // Validate packet length per FeliCa spec before indexing byte 0.
        if (commandPacket.size < 1 + 1 + 8) {
            Log.w(TAG, "Packet too short: size=${commandPacket.size}")
            NfcDiagStore.recordFrame(
                command = "Malformed",
                responded = false,
                rxHex = bytesToHex(commandPacket),
                note = "Too short (${commandPacket.size}B)"
            )
            return null
        }
        val declared = commandPacket[0].toInt() and 0xFF
        if (commandPacket.size != declared) {
            Log.w(TAG, "Invalid packet length: size=${commandPacket.size} declared=$declared")
            NfcDiagStore.recordFrame(
                command = "Malformed",
                responded = false,
                rxHex = bytesToHex(commandPacket),
                note = "Len mismatch (${commandPacket.size}!=$declared)"
            )
            return null
        }

        return when (val cmdCode = commandPacket[1].toInt() and 0xFF) {
            0x06 -> handleRead(commandPacket)
            0x08 -> handleWrite(commandPacket)
            else -> {
                val cmdHex = "0x%02X".format(cmdCode)
                NfcDiagStore.recordFrame(
                    command = "$cmdHex Unknown",
                    responded = false,
                    rxHex = bytesToHex(commandPacket),
                    note = "Unsupported"
                )
                Log.i("KonamikU-Event", "KM_EVENT:HCEF_RX cmd=$cmdHex responded=false")
                null
            }
        }
    }

    // ── Card init ──

    /**
     * Rebuilds the cached card. Suspending, so it only ever runs on
     * [serviceScope]; a generation is recorded *after* the read so a switch
     * that lands mid-read is not silently marked as loaded.
     */
    private suspend fun reloadCard() = reloadLock.withLock {
        val generation = cardGeneration
        val card = tryInitCard()
        felicaCard = card
        loadedGeneration = generation
        scannedInCurrentField = false
    }

    private suspend fun tryInitCard(): FelicaCard? = runCatching {
        val active = applicationContext.loadActiveCard()
            ?: return@runCatching null.also { Log.w(TAG, "No active card found for emulation") }

        val realIdm   = active.card.idm.uppercase()
        val activeIdm = resolveActiveIdm(active.card.idm, active.config)
        Log.i(
            TAG,
            "Initialized: IDm=${Log.redactIdm(activeIdm)}, real=${Log.redactIdm(realIdm)}, " +
                "head=${active.config.idmHeadOverride}, format=${active.config.responseFormat}, " +
                "dfc=${active.config.issuerDfc}, spad0=${Log.redactSpad0(active.config.spad0Hex)}"
        )
        FelicaCard(this, activeIdm = activeIdm, realIdm = realIdm, config = active.config)
    }.getOrElse { e ->
        Log.e(TAG, "Failed to init emulation card: ${e.message}")
        null
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    // ── FeliCa command handlers ──

    private fun handleRead(cmd: ByteArray): ByteArray? {
        // 1 len + 1 cmd + 8 IDm + 1 service count + 1 block count
        if (cmd.size < 12) return null
        val card = felicaCard ?: return null

        return runCatching {
            val serviceCount = cmd[10].toInt() and 0xFF
            // The service list occupies 2 bytes per entry.
            var pos = 11 + (serviceCount * 2)
            if (pos >= cmd.size) {
                Log.w(TAG, "Service list overruns frame: count=$serviceCount size=${cmd.size}")
                return null
            }
            val blockCount = cmd[pos++].toInt() and 0xFF

            val requestedBlocks = parseFelicaBlockList(cmd, pos, blockCount) ?: run {
                Log.w(TAG, "Block list overruns frame: count=$blockCount size=${cmd.size}")
                return null
            }
            val blockData = requestedBlocks.map(card::readBlock)

            val responseLen = 1 + 1 + 8 + 1 + 1 + 1 + blockData.size * 16
            if (responseLen > 255) {
                // A FeliCa response frame is limited to one length byte.
                Log.w(TAG, "Response too large: $blockCount blocks -> $responseLen bytes")
                return null
            }

            val response = ByteArray(responseLen).also { r ->
                var idx = 0
                r[idx++] = responseLen.toByte()
                r[idx++] = 0x07
                card.activeIdmBytes.copyInto(r, idx); idx += 8
                r[idx++] = 0x00   // status flag 1
                r[idx++] = 0x00   // status flag 2
                r[idx++] = blockData.size.toByte()
                for (b in blockData) { b.copyInto(r, idx); idx += 16 }
            }

            val serviceCodes = parseFelicaServiceCodes(cmd)
            NfcDiagStore.recordFrame(
                command = "0x06 Read",
                blocks = requestedBlocks,
                responded = true,
                serviceCodes = serviceCodes,
                rxHex = bytesToHex(cmd),
                txHex = bytesToHex(response)
            )
            Log.i("KonamikU-Event", "KM_EVENT:HCEF_RX cmd=0x06 blocks=${requestedBlocks.size} responded=true")
            scannedInCurrentField = true
            fireScanBroadcast()
            response
        }.getOrNull()
    }

    private fun handleWrite(cmd: ByteArray): ByteArray? {
        if (cmd.size < 12) return null
        val card = felicaCard ?: return null
        val serviceCodes = parseFelicaServiceCodes(cmd)
        val serviceCount = cmd[10].toInt() and 0xFF
        val blockPos = 11 + serviceCount * 2
        val blocks = if (blockPos < cmd.size) {
            val blockCount = cmd[blockPos].toInt() and 0xFF
            parseFelicaBlockList(cmd, blockPos + 1, blockCount).orEmpty()
        } else {
            emptyList()
        }
        val resp = ByteArray(1 + 1 + 8 + 2)  // len + 0x09 + IDm + 2 status flags
        resp[0] = resp.size.toByte()
        resp[1] = 0x09
        card.activeIdmBytes.copyInto(resp, 2)
        NfcDiagStore.recordFrame(
            command = "0x08 Write",
            blocks = blocks,
            responded = true,
            serviceCodes = serviceCodes,
            rxHex = bytesToHex(cmd),
            txHex = bytesToHex(resp)
        )
        Log.i("KonamikU-Event", "KM_EVENT:HCEF_RX cmd=0x08 responded=true")
        scannedInCurrentField = true
        return resp
    }

    private fun fireScanBroadcast() {
        runCatching {
            sendBroadcast(Intent(ScanReceiver.ACTION_SCAN).setPackage(packageName))
        }.ignore()
    }

    override fun onDeactivated(reason: Int) {
        Log.d(TAG, "onDeactivated reason=$reason")
        NfcDiagStore.recordDeactivated(reason)
        if (scannedInCurrentField) {
            scannedInCurrentField = false
            serviceScope.launch {
                val autoStop = runCatching {
                    AppDataStore(applicationContext).autoStopAfterScan.first()
                }.getOrDefault(false)
                if (autoStop) {
                    Log.i(TAG, "Auto-stopping emulation after scan (onDeactivated reason=$reason)")
                    runCatching {
                        startActivity(
                            Intent(applicationContext, NfcActionActivity::class.java)
                                .setAction(LiveUpdateManager.ACTION_TOGGLE_ACTIVATE)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.onFailure { e ->
                        Log.w(TAG, "Auto-stop launch failed: ${e.message}")
                    }
                }
            }
        }
    }
}
