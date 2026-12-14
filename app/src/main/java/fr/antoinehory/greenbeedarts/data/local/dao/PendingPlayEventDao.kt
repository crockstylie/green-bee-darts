package fr.antoinehory.greenbeedarts.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import fr.antoinehory.greenbeedarts.data.local.entity.PendingPlayEventEntity

@Dao
interface PendingPlayEventDao {
    @Query("SELECT * FROM pending_play_events WHERE pendingDelta > 0")
    suspend fun getAllPending(): List<PendingPlayEventEntity>

    @Query("SELECT * FROM pending_play_events WHERE eventId = :eventId LIMIT 1")
    suspend fun getById(eventId: String): PendingPlayEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PendingPlayEventEntity)

    @Query("DELETE FROM pending_play_events WHERE eventId = :eventId")
    suspend fun deleteById(eventId: String)
}
