package fr.antoinehory.greenbeedarts.domain.achievement

/**
 * Catalogue des 8 événements Google Play Jeux.
 */
enum class PlayEventId(
    val xmlKey: String,
    val fallbackPlayGamesId: String,
) {
    DARTS_THROWN(
        xmlKey = "event_darts_thrown",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQIA",
    ),
    MATCHES_COMPLETED(
        xmlKey = "event_matches_completed",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQIQ",
    ),
    ONE_EIGHTIES_SCORED(
        xmlKey = "event_180s_scored",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQIg",
    ),
    BULLSEYES_HIT(
        xmlKey = "event_bullseyes_hit",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQIw",
    ),
    CHECKOUTS_COMPLETED(
        xmlKey = "event_checkouts_completed",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQJA",
    ),
    WIRE_BOUNCEOUTS(
        xmlKey = "event_wire_bounceouts",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQJQ",
    ),
    SCORER_MATCHES(
        xmlKey = "event_scorer_matches",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQJg",
    ),
    MULTIPLAYER_MATCHES(
        xmlKey = "event_multiplayer_matches",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQJw",
    ),
}
