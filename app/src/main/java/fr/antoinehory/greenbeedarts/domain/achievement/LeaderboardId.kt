package fr.antoinehory.greenbeedarts.domain.achievement

/**
 * Catalogue des 6 classements Google Play Jeux (tous strictement `VIRTUAL_ONLY`).
 */
enum class LeaderboardId(
    val xmlKey: String,
    val fallbackPlayGamesId: String,
    val ascendingIsBetter: Boolean = false,
) {
    BEST_HIGH_SCORE(
        xmlKey = "leaderboard_best_high_score",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQGg",
    ),
    BEST_501_3DART_AVERAGE(
        xmlKey = "leaderboard_best_501_3dart_average",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQGw",
    ),
    FASTEST_501_DARTS(
        xmlKey = "leaderboard_fastest_501_darts",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQHA",
        ascendingIsBetter = true,
    ),
    TOTAL_180S(
        xmlKey = "leaderboard_total_180s",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQHQ",
    ),
    BOBS_27_HIGH_SCORE(
        xmlKey = "leaderboard_bobs_27_high_score",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQHg",
    ),
    PUB_LEGEND_WINS(
        xmlKey = "leaderboard_pub_legend_wins",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQHw",
    ),
}
