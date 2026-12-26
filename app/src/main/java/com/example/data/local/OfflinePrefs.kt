package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.LevelInfo
import com.example.data.RankTier
import com.example.data.SENTENCE_CHALLENGES
import com.example.data.levelInfoForXp
import com.example.data.nextRankAfter
import com.example.data.progressToNextRank
import com.example.data.rankForXp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studyPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "studydesk_prefs")

/**
 * Default endless queue starts with juicy mid-range & harder sentences (Tier 3 -> 4 -> 2 -> 5 -> 1)
 * instead of ultra-simple 3-word phrases, looping forever without repeating.
 */
private val ALL_CHALLENGE_IDS: List<String> by lazy {
    val tierPriority = mapOf(3 to 0, 4 to 1, 2 to 2, 5 to 3, 1 to 4)
    SENTENCE_CHALLENGES
        .sortedBy { tierPriority[it.tier] ?: it.tier }
        .map { it.id }
}

/**
 * Normalizes a persisted comma-separated queue string so it always contains every challenge ID once,
 * preserving the exact rotated order (already-seen sentences stay pushed to the very end).
 */
private fun normalizeQueue(raw: String?): List<String> {
    val validSet = ALL_CHALLENGE_IDS.toSet()
    val parsed = raw
        ?.split(',')
        ?.map { it.trim() }
        ?.filter { it in validSet }
        ?.distinct()
        ?: emptyList()
    val missing = ALL_CHALLENGE_IDS.filter { it !in parsed }
    return parsed + missing
}

data class LocalProgress(
    val learnedWordIds: Set<String> = emptySet(),
    val gameXp: Int = 0,
    val gameStreak: Int = 0,
    val bestStreak: Int = 0,
    val solvedTotal: Int = 0,
    val queueOrder: List<String> = ALL_CHALLENGE_IDS,
    val autoSpeakEnabled: Boolean = true,
    val isLoaded: Boolean = false,
) {
    val levelInfo: LevelInfo
        get() = levelInfoForXp(gameXp)

    val levelNumber: Int
        get() = levelInfo.level

    val levelLabel: String
        get() = "Level $levelNumber"

    val levelProgress: Float
        get() = levelInfo.progress

    val xpRemainingToNextLevel: Int
        get() = levelInfo.remainingXp

    val currentRank: RankTier
        get() = rankForXp(gameXp)

    val nextRank: RankTier?
        get() = nextRankAfter(currentRank)

    val rankProgress: Float
        get() = progressToNextRank(gameXp, currentRank, nextRank)

    val xpRemainingToNextRank: Int
        get() = nextRank?.let { (it.minXp - gameXp).coerceAtLeast(0) } ?: 0
}

class OfflinePrefs(private val context: Context) {

    private object Keys {
        val LEARNED_WORDS = stringSetPreferencesKey("learned_words")
        val GAME_XP = intPreferencesKey("game_xp")
        val GAME_STREAK = intPreferencesKey("game_streak")
        val BEST_STREAK = intPreferencesKey("best_streak")
        val SOLVED_TOTAL = intPreferencesKey("solved_total")
        val QUEUE_ORDER = stringPreferencesKey("sentence_queue_order_v2")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_enabled")
    }

    val progressFlow: Flow<LocalProgress> = context.studyPrefsDataStore.data.map { prefs ->
        LocalProgress(
            learnedWordIds = prefs[Keys.LEARNED_WORDS] ?: emptySet(),
            gameXp = prefs[Keys.GAME_XP] ?: 0,
            gameStreak = prefs[Keys.GAME_STREAK] ?: 0,
            bestStreak = prefs[Keys.BEST_STREAK] ?: 0,
            solvedTotal = prefs[Keys.SOLVED_TOTAL] ?: 0,
            queueOrder = normalizeQueue(prefs[Keys.QUEUE_ORDER]),
            autoSpeakEnabled = prefs[Keys.AUTO_SPEAK] ?: true,
            isLoaded = true,
        )
    }

    suspend fun toggleLearnedWord(wordId: String) {
        context.studyPrefsDataStore.edit { prefs ->
            val current = prefs[Keys.LEARNED_WORDS] ?: emptySet()
            prefs[Keys.LEARNED_WORDS] = if (wordId in current) current - wordId else current + wordId
        }
    }

    /**
     * Immediately rotates the shown sentence to the VERY END of the persistent queue (position #360).
     */
    suspend fun rotateChallengeToBack(challengeId: String) {
        context.studyPrefsDataStore.edit { prefs ->
            val queue = normalizeQueue(prefs[Keys.QUEUE_ORDER])
            val rotated = queue.filter { it != challengeId } + challengeId
            prefs[Keys.QUEUE_ORDER] = rotated.joinToString(",")
        }
    }

    /** Returns (oldXp, newXp) so callers can check both Level Up and Rank Up transitions cleanly. */
    suspend fun recordCorrectSentence(xpGain: Int): Pair<Int, Int> {
        var oldXp = 0
        var newXp = 0
        context.studyPrefsDataStore.edit { prefs ->
            oldXp = prefs[Keys.GAME_XP] ?: 0
            newXp = oldXp + xpGain
            val nextStreak = (prefs[Keys.GAME_STREAK] ?: 0) + 1
            val prevBest = prefs[Keys.BEST_STREAK] ?: 0
            prefs[Keys.GAME_STREAK] = nextStreak
            if (nextStreak > prevBest) prefs[Keys.BEST_STREAK] = nextStreak
            prefs[Keys.GAME_XP] = newXp
            prefs[Keys.SOLVED_TOTAL] = (prefs[Keys.SOLVED_TOTAL] ?: 0) + 1
        }
        return oldXp to newXp
    }

    suspend fun recordWrongSentence() {
        context.studyPrefsDataStore.edit { prefs ->
            prefs[Keys.GAME_STREAK] = 0
        }
    }

    suspend fun setAutoSpeakEnabled(enabled: Boolean) {
        context.studyPrefsDataStore.edit { prefs ->
            prefs[Keys.AUTO_SPEAK] = enabled
        }
    }
}
