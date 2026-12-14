package fr.antoinehory.greenbeedarts.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Persistance locale des 25 succès Google Play Jeux :
 * - [lifetimeCount] continue d'augmenter indéfiniment après déblocage (rangs locaux).
 * - [syncedWithPlayGames] pilote la file d'attente hors-ligne vers PGS v2.
 */
@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val isUnlocked: Boolean = false,
    val unlockedAtEpochMs: Long? = null,
    val progressSteps: Int = 0,
    val lifetimeCount: Int = 0,
    val syncedWithPlayGames: Boolean = true,
)
