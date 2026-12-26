package com.example.data

import androidx.compose.ui.graphics.Color

data class RankTier(
    val id: String,
    val name: String,
    val minXp: Int,
    val tagline: String,
    val primaryColor: Color,
    val secondaryColor: Color,
)

/**
 * Gradual Free Fire MAX-style rank ladder driven by XP.
 * Every sub-tier requires steady practice so climbing feels truly rewarding and earned.
 */
val RANK_LADDER: List<RankTier> = listOf(
    RankTier("bronze_1", "Bronze I", 0, "Beginning your journey", Color(0xFFB87333), Color(0xFF8C5220)),
    RankTier("bronze_2", "Bronze II", 150, "Finding your rhythm", Color(0xFFB87333), Color(0xFF8C5220)),
    RankTier("bronze_3", "Bronze III", 350, "Building steady habits", Color(0xFFA86428), Color(0xFF7A4418)),

    RankTier("silver_1", "Silver I", 600, "Consistent daily learner", Color(0xFF7B8E9F), Color(0xFF516170)),
    RankTier("silver_2", "Silver II", 950, "Growing vocabulary fast", Color(0xFF7B8E9F), Color(0xFF516170)),
    RankTier("silver_3", "Silver III", 1350, "Strong momentum ahead", Color(0xFF667A8C), Color(0xFF425260)),

    RankTier("gold_1", "Gold I", 1850, "Shining with sharp focus", Color(0xFFD4A017), Color(0xFF9F7200)),
    RankTier("gold_2", "Gold II", 2450, "Polished everyday sentences", Color(0xFFD4A017), Color(0xFF9F7200)),
    RankTier("gold_3", "Gold III", 3150, "Confident translator", Color(0xFFC59010), Color(0xFF8F6500)),
    RankTier("gold_4", "Gold IV", 4000, "Nearly ready for Platinum", Color(0xFFB58008), Color(0xFF7F5800)),

    RankTier("plat_1", "Platinum I", 5000, "Rising above the crowd", Color(0xFF239BA7), Color(0xFF156973)),
    RankTier("plat_2", "Platinum II", 6200, "Sharp mind, calm answers", Color(0xFF239BA7), Color(0xFF156973)),
    RankTier("plat_3", "Platinum III", 7600, "Mastery taking shape", Color(0xFF1B8894), Color(0xFF105861)),
    RankTier("plat_4", "Platinum IV", 9200, "Elite practice streak", Color(0xFF147782), Color(0xFF0C4850)),

    RankTier("dia_1", "Diamond I", 11000, "Rare dedication & skill", Color(0xFF2A7DE1), Color(0xFF174EA6)),
    RankTier("dia_2", "Diamond II", 13200, "Unstoppable progress", Color(0xFF2A7DE1), Color(0xFF174EA6)),
    RankTier("dia_3", "Diamond III", 15800, "Commanding long sentences", Color(0xFF1F69C4), Color(0xFF123F87)),
    RankTier("dia_4", "Diamond IV", 18800, "One step from Heroic", Color(0xFF1755A6), Color(0xFF0D316E)),

    RankTier("heroic", "Heroic", 22500, "True hero of consistency", Color(0xFFD6335C), Color(0xFF96193A)),
    RankTier("grandmaster", "Grandmaster", 28000, "Among the very finest", Color(0xFFE65100), Color(0xFFB71C1C)),
    RankTier("legend", "Legend", 36000, "Immortal champion of English", Color(0xFF31245C), Color(0xFF6A4CA3)),
)

fun rankForXp(xp: Int): RankTier =
    RANK_LADDER.lastOrNull { xp >= it.minXp } ?: RANK_LADDER.first()

fun nextRankAfter(rank: RankTier): RankTier? {
    val idx = RANK_LADDER.indexOfFirst { it.id == rank.id }
    return if (idx in 0 until RANK_LADDER.lastIndex) RANK_LADDER[idx + 1] else null
}

fun progressToNextRank(xp: Int, currentRank: RankTier, nextRank: RankTier?): Float {
    if (nextRank == null) return 1f
    val span = (nextRank.minXp - currentRank.minXp).coerceAtLeast(1)
    return ((xp - currentRank.minXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
}

/**
 * Gradual Free Fire MAX-style XP-to-Level curve:
 * Level 1 -> 2 needs 120 XP, Level 2 -> 3 needs 155 XP, scaling gently by +35 XP each level.
 */
data class LevelInfo(
    val level: Int,
    val xpIntoLevel: Int,
    val xpNeededForNext: Int,
) {
    val progress: Float get() = (xpIntoLevel.toFloat() / xpNeededForNext.toFloat()).coerceIn(0f, 1f)
    val remainingXp: Int get() = (xpNeededForNext - xpIntoLevel).coerceAtLeast(0)
}

fun levelInfoForXp(totalXp: Int): LevelInfo {
    var level = 1
    var remaining = totalXp.coerceAtLeast(0)
    var needed = 120
    while (remaining >= needed) {
        remaining -= needed
        level++
        needed += 35
    }
    return LevelInfo(level = level, xpIntoLevel = remaining, xpNeededForNext = needed)
}
