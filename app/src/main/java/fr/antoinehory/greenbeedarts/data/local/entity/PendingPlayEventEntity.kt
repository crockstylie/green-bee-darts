package fr.antoinehory.greenbeedarts.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * File d'attente hors-ligne des deltas d'événements Play Jeux (`EventsClient`).
 */
@Entity(tableName = "pending_play_events")
data class PendingPlayEventEntity(
    @PrimaryKey val eventId: String,
    val pendingDelta: Int = 0,
)
