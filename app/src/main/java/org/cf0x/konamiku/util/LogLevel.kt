package org.cf0x.konamiku.util

import android.util.Log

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
 * Level-gated logging wrapper.
 *
 * The default is NONE: diagnostic logging has a real power cost on a device
 * that is polling NFC all day, and it is opt-in only while investigating.
 *
 * In the app process the level is set from DataStore at startup. The Xposed
 * module runs inside com.android.nfc, a different process, so it keeps its own
 * instance and refreshes it from PmmConfigProvider / a config broadcast.
 */
object KonamikuLog {
    @Volatile
    private var level: LogLevel = LogLevel.NONE

    fun setLevel(value: LogLevel) {
        level = value
    }

    fun current(): LogLevel = level

    private fun enabled(need: LogLevel) = level.code >= need.code

    fun e(tag: String, msg: String) {
        if (enabled(LogLevel.ERROR)) Log.e(tag, msg)
    }

    fun e(tag: String, msg: String, tr: Throwable) {
        if (enabled(LogLevel.ERROR)) Log.e(tag, msg, tr)
    }

    fun w(tag: String, msg: String) {
        if (enabled(LogLevel.WARNING)) Log.w(tag, msg)
    }

    fun w(tag: String, msg: String, tr: Throwable) {
        if (enabled(LogLevel.WARNING)) Log.w(tag, msg, tr)
    }

    fun i(tag: String, msg: String) {
        if (enabled(LogLevel.INFO)) Log.i(tag, msg)
    }

    fun d(tag: String, msg: String) {
        if (enabled(LogLevel.DEBUG)) Log.d(tag, msg)
    }

    fun v(tag: String, msg: String) {
        if (enabled(LogLevel.VERBOSE)) Log.v(tag, msg)
    }

    /**
     * For fatal injection failures only. These are rare enough that even the
     * NONE level must not hide them; otherwise the status panel lies with no
     * way to find out why.
     */
    fun critical(tag: String, msg: String) {
        Log.e(tag, msg)
    }
}
