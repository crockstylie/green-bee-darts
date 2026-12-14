package fr.antoinehory.greenbeedarts.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Statistiques cumulées par scope ([scope] = VIRTUAL_DARTS ou REAL_BOARD_SCORER).
 * Garantit une séparation stricte entre adresse virtuelle et parties réelles.
 */
@Entity(tableName = "player_stats")
data class PlayerStatsEntity(
    @PrimaryKey val scope: String,
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val totalDartsThrown: Int = 0,
    val totalPointsScored: Int = 0,
    val totalFirst9Points: Int = 0,
    val totalFirst9Darts: Int = 0,
    val bestCheckout: Int = 0,
    val count180s: Int = 0,
    val count140Plus: Int = 0,
    val count100Plus: Int = 0,
    val recent3daJson: String = "[]",
    val segmentCountsJson: String = "{}",
    val heatmapPointsJson: String = "[]",
    val bestHighScore: Int = 0,
    val best501ThreeDaX100: Long = 0L,
    val fastest501Darts: Int? = null,
    val bobs27HighScore: Int = 0,
    val pubLegendWins: Int = 0,
    val wonModesJson: String = "[]",
    val unlockedCosmeticsJson: String = "[]",
)
