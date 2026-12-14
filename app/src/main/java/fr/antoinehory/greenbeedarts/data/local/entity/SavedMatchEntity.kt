package fr.antoinehory.greenbeedarts.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Partie sauvegardée dans Room (reprise automatique depuis l'accueil + historique détaillé).
 */
@Entity(tableName = "saved_matches")
data class SavedMatchEntity(
    @PrimaryKey val matchId: String,
    val sessionType: String,
    val mode: String,
    val title: String,
    val playerNamesSummary: String,
    val scoresPreview: String,
    val winnerName: String?,
    val isFinished: Boolean,
    val payloadJson: String,
    val updatedAtEpochMs: Long,
)
