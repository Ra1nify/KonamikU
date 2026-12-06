package org.cf0x.konamiku.util

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ordered from quietest to noisiest; the numeric codes are persisted. */
enum class LogLevel(val code: Int) {
    NONE(0),
    ERROR(1),
    WARNING(2),
    INFO(3),
    DEBUG(4),
    VERBOSE(5);

    companion object {
        fun fromCode(code: Int): LogLevel =
            entries.firstOrNull { it.code == code } ?: NONE
    }
}

/**
 * Level-gated logging wrapper with an in-memory ring buffer and automatic redaction.
 *
 * The default is NONE: diagnostic logging has a real power cost on a device
 * that is polling NFC all day, and it is opt-in only while investigating.
 *
 * In the app process the level is set from DataStore at startup. The Xposed
 * module runs inside com.android.nfc, a different process, so it keeps its own
 * instance and refreshes it from PmmConfigProvider / a config broadcast.
 */
object KonamikuLog {
    private const val MAX_BUFFERED_LOGS = 500

    private val hex16Or32Regex = Regex("\\b[0-9A-Fa-f]{16}(?:[0-9A-Fa-f]{16})?\\b")
    private val safeProtocolHex16 = setOf(
        "00F1000000014300",
        "FFFFFFFFFFFFFFFF",
        "0000000000000000",
        "012E000000000001",
        "02FE000000000000"
    )

    private val ringBuffer = ArrayDeque<String>(MAX_BUFFERED_LOGS)
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    @Volatile
    private var level: LogLevel = LogLevel.NONE

    fun setLevel(value: LogLevel) {
        level = value
    }

    fun current(): LogLevel = level

    private fun enabled(need: LogLevel) = level.code >= need.code

    /** Masks a card IDm / NFCID2, keeping only prefix, suffix, and length for diagnostics. */
    fun redactIdm(raw: String?): String {
        val clean = raw?.trim()?.uppercase().orEmpty()
        if (clean.isEmpty()) return "<empty>"
        return if (clean.length >= 8) {
            "${clean.take(4)}********${clean.takeLast(4)}(len=${clean.length})"
        } else {
            "<redacted len=${clean.length}>"
        }
    }

    /** Replaces SPAD0 hex payloads with length metadata only. */
    fun redactSpad0(raw: String?): String {
        val clean = raw?.replace(" ", "").orEmpty()
        return if (clean.isEmpty()) "<empty>" else "<set len=${clean.length}>"
    }

    /** Redacts 16-hex and 32-hex card identifiers inside arbitrary log text while preserving fixed protocol constants. */
    fun redactSensitiveHex(text: String): String =
        hex16Or32Regex.replace(text) { match ->
            val upper = match.value.uppercase()
            when {
                upper in safeProtocolHex16 -> match.value
                upper.length == 32 -> "<redacted-hex32>"
                else -> "${upper.take(4)}********${upper.takeLast(4)}"
            }
        }

    private fun appendToRing(levelChar: Char, tag: String, safeMsg: String) {
        val ts = synchronized(timeFormat) { timeFormat.format(Date()) }
        val line = "$ts $levelChar/$tag: $safeMsg"
        synchronized(ringBuffer) {
            if (ringBuffer.size >= MAX_BUFFERED_LOGS) {
                ringBuffer.removeFirst()
            }
            ringBuffer.addLast(line)
        }
    }

    fun dumpBufferedLogs(): String = synchronized(ringBuffer) {
        if (ringBuffer.isEmpty()) "(no buffered logs)" else ringBuffer.joinToString("\n")
    }

    fun e(tag: String, msg: String) {
        if (enabled(LogLevel.ERROR)) {
            val safe = redactSensitiveHex(msg)
            appendToRing('E', tag, safe)
            Log.e(tag, safe)
        }
    }

    fun e(tag: String, msg: String, tr: Throwable) {
        if (enabled(LogLevel.ERROR)) {
            val safe = redactSensitiveHex(msg)
            appendToRing('E', tag, "$safe (${tr.javaClass.simpleName}: ${tr.message})")
            Log.e(tag, safe, tr)
        }
    }

    fun w(tag: String, msg: String) {
        if (enabled(LogLevel.WARNING)) {
            val safe = redactSensitiveHex(msg)
            appendToRing('W', tag, safe)
            Log.w(tag, safe)
        }
    }

    fun w(tag: String, msg: String, tr: Throwable) {
        if (enabled(LogLevel.WARNING)) {
            val safe = redactSensitiveHex(msg)
            appendToRing('W', tag, "$safe (${tr.javaClass.simpleName}: ${tr.message})")
            Log.w(tag, safe, tr)
        }
    }

    fun i(tag: String, msg: String) {
        if (enabled(LogLevel.INFO)) {
            val safe = redactSensitiveHex(msg)
            appendToRing('I', tag, safe)
            Log.i(tag, safe)
        }
    }

    fun d(tag: String, msg: String) {
        if (enabled(LogLevel.DEBUG)) {
            val safe = redactSensitiveHex(msg)
            appendToRing('D', tag, safe)
            Log.d(tag, safe)
        }
    }

    fun v(tag: String, msg: String) {
        if (enabled(LogLevel.VERBOSE)) {
            val safe = redactSensitiveHex(msg)
            appendToRing('V', tag, safe)
            Log.v(tag, safe)
        }
    }

    /**
     * High-importance diagnostic log gated at [LogLevel.INFO].
     * [LogLevel.NONE] stays completely silent to avoid background power cost.
     */
    fun critical(tag: String, msg: String) {
        if (enabled(LogLevel.INFO)) {
            val safe = redactSensitiveHex(msg)
            appendToRing('E', tag, safe)
            Log.e(tag, safe)
        }
    }
}
