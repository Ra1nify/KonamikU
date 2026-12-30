package org.cf0x.konamiku.system

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import org.cf0x.konamiku.MainActivity
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.NfcCard
import org.cf0x.konamiku.nfc.EmuCard
import org.cf0x.konamiku.util.KonamikuLog as Log

/**
 * Publishes up to [MAX_SHORTCUTS] dynamic App Shortcuts representing the most recently
 * activated cards. Tapping a shortcut launches [MainActivity] with [EmuCard.EXTRA_AUTO_ACTIVATE].
 */
object CardShortcutManager {

    private const val TAG = "KonamikU-Shortcuts"
    const val MAX_SHORTCUTS = 3

    /** Resolves up to [maxCount] existing cards ordered by [recentCardIds]. */
    internal fun resolveRecentCards(
        cards: List<NfcCard>,
        recentCardIds: List<String>,
        maxCount: Int = MAX_SHORTCUTS
    ): List<NfcCard> {
        if (cards.isEmpty() || recentCardIds.isEmpty()) return emptyList()
        val byId = cards.associateBy { it.id }
        return recentCardIds
            .asSequence()
            .distinct()
            .mapNotNull { byId[it] }
            .take(maxCount)
            .toList()
    }

    fun sync(context: Context, cards: List<NfcCard>, recentCardIds: List<String>) {
        runCatching {
            val recentCards = resolveRecentCards(cards, recentCardIds)
            val icon = IconCompat.createWithResource(context, R.mipmap.ic_launcher_round)
            val shortcuts = recentCards.mapIndexed { rank, card ->
                val label = card.name.trim().ifEmpty { card.idm }
                val intent = Intent(context, MainActivity::class.java)
                    .setAction(Intent.ACTION_VIEW)
                    .putExtra(EmuCard.EXTRA_AUTO_ACTIVATE, card.id)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                ShortcutInfoCompat.Builder(context, "card_${card.id}")
                    .setShortLabel(label)
                    .setLongLabel(label)
                    .setIcon(icon)
                    .setRank(rank)
                    .setIntent(intent)
                    .build()
            }
            ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
        }.onFailure { e ->
            Log.w(TAG, "Failed to sync dynamic shortcuts: ${e.message}")
        }
    }
}
