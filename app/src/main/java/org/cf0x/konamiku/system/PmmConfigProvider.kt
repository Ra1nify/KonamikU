package org.cf0x.konamiku.system

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri

/**
 * Cross-process ContentProvider that exposes the PMm Tool enabled state.
 *
 * The Xposed module (running in `com.android.nfc` process) queries this
 * provider to decide whether to inject [libpmm.so] into the NFC process.
 *
 * URI: `content://org.cf0x.konamiku.pmmconfig/pmm_enabled`
 * Returns a single row with column "enabled" (int: 1 or 0).
 */
class PmmConfigProvider : ContentProvider() {

    companion object {
        private const val AUTHORITY = "org.cf0x.konamiku.pmmconfig"
        private const val PATH_PMM_ENABLED = "pmm_enabled"
        private const val CODE_PMM_ENABLED = 1
        private const val PATH_LOG_LEVEL = "log_level"
        private const val CODE_LOG_LEVEL = 2
        private const val PATH_NONCE = "nonce"
        private const val CODE_NONCE = 3

        private val URI_MATCHER = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, PATH_PMM_ENABLED, CODE_PMM_ENABLED)
            addURI(AUTHORITY, PATH_LOG_LEVEL, CODE_LOG_LEVEL)
            addURI(AUTHORITY, PATH_NONCE, CODE_NONCE)
        }

        /** Shared secret for the hook-state broadcast. Only the NFC process can read it. */
        val NONCE: String = java.util.UUID.randomUUID().toString()
        val NONCE_URI: Uri = Uri.parse("content://$AUTHORITY/$PATH_NONCE")

        /** Current PMm enabled state, updated by the main app. */
        @Volatile
        var pmmEnabled: Boolean = true

        const val PREFS_NAME = "Konamiku_config"
        const val KEY_PMM_ENABLED = "pmm_enabled"
        const val KEY_LOG_LEVEL = "log_level"

        /** Last level seen in this process; the NFC process must use query(). */
        @Volatile
        var logLevelCode: Int = 0

        fun hasLogLevel(context: Context): Boolean =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .contains(KEY_LOG_LEVEL)

        fun readLogLevel(context: Context): Int =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(KEY_LOG_LEVEL, 0)

        fun writeLogLevel(context: Context, code: Int) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_LOG_LEVEL, code)
                .apply()
            logLevelCode = code
        }

        val LOG_LEVEL_URI: Uri = Uri.parse("content://$AUTHORITY/$PATH_LOG_LEVEL")

        /**
         * The provider lives in the main app process, so a synchronous
         * SharedPreferences read is safe on a binder thread and survives an
         * app-process restart. DataStore alone cannot be read synchronously,
         * which is why the setting was silently reset to "true" on cold start.
         */
        fun readPersisted(context: Context): Boolean =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_PMM_ENABLED, true)

        fun writePersisted(context: Context, value: Boolean) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_PMM_ENABLED, value)
                .apply()
            pmmEnabled = value
        }

        val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY/$PATH_PMM_ENABLED")
    }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        return when (URI_MATCHER.match(uri)) {
            CODE_PMM_ENABLED -> {
                val enabled = context?.let { readPersisted(it) } ?: pmmEnabled
                val cursor = MatrixCursor(arrayOf("enabled"))
                cursor.addRow(arrayOf(if (enabled) 1 else 0))
                cursor
            }
            CODE_LOG_LEVEL -> {
                val code = context?.let { readLogLevel(it) } ?: logLevelCode
                val cursor = MatrixCursor(arrayOf("level"))
                cursor.addRow(arrayOf(code))
                cursor
            }
            CODE_NONCE -> {
                if (!callerIsNfcProcess()) return null
                val cursor = MatrixCursor(arrayOf("nonce"))
                cursor.addRow(arrayOf(NONCE))
                cursor
            }
            else -> null
        }
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        // The provider is exported so the module in com.android.nfc can read
        // it, which also exposes writes to every other app on the device.
        // Reads are harmless (the value is a user preference), writes are not:
        // refuse anything that is not this app writing to itself.
        if (!callerIsSelf()) {
            return 0
        }
        return when (URI_MATCHER.match(uri)) {
            CODE_PMM_ENABLED -> {
                values?.getAsInteger("enabled")?.let { v ->
                    context?.let { writePersisted(it, v == 1) } ?: run { pmmEnabled = v == 1 }
                }
                1 // number of rows affected
            }
            CODE_LOG_LEVEL -> {
                values?.getAsInteger("level")?.let { v ->
                    context?.let { writeLogLevel(it, v) } ?: run { logLevelCode = v }
                }
                1
            }
            else -> 0
        }
    }

    /**
     * Binder calls made by our own process (and by the system on our behalf)
     * report our uid or the system uid; anything else is a third party.
     */
    private fun callerIsSelf(): Boolean = runCatching {
        val uid = android.os.Binder.getCallingUid()
        uid == android.os.Process.myUid() || uid == android.os.Process.SYSTEM_UID
    }.getOrDefault(false)

    /** The module runs in com.android.nfc (some ROMs ship com.miui.nfc classes there). */
    private fun callerIsNfcProcess(): Boolean = runCatching {
        val uid = android.os.Binder.getCallingUid()
        if (uid == android.os.Process.myUid() || uid == android.os.Process.SYSTEM_UID) {
            return@runCatching true
        }
        // Resolve the NFC UID directly: getPackagesForUid() can be filtered by
        // package visibility on newer Android versions, but ApplicationInfo
        // lookup for a known package is not.
        val pm = context?.packageManager ?: return@runCatching false
        val uidMatches = { pkg: String ->
            runCatching { pm.getApplicationInfo(pkg, 0).uid }.getOrNull() == uid
        }
        uidMatches("com.android.nfc") || uidMatches("com.miui.nfc")
    }.getOrDefault(false)

    override fun getType(uri: Uri): String? = when (URI_MATCHER.match(uri)) {
        CODE_PMM_ENABLED -> "vnd.android.cursor.item/vnd.konamiku.pmm_enabled"
        CODE_LOG_LEVEL   -> "vnd.android.cursor.item/vnd.konamiku.log_level"
        CODE_NONCE       -> "vnd.android.cursor.item/vnd.konamiku.nonce"
        else             -> null
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
