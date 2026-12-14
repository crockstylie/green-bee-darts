package fr.antoinehory.greenbeedarts.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import fr.antoinehory.greenbeedarts.data.local.entity.SavedMatchEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MatchDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(match: SavedMatchEntity)

    @Query("SELECT * FROM saved_matches WHERE isFinished = 0 ORDER BY updatedAtEpochMs DESC LIMIT 1")
    fun observeLatestInProgress(): Flow<SavedMatchEntity?>

    @Query("SELECT * FROM saved_matches WHERE isFinished = 1 ORDER BY updatedAtEpochMs DESC LIMIT 40")
    fun observeFinishedMatches(): Flow<List<SavedMatchEntity>>

    @Query("SELECT * FROM saved_matches WHERE matchId = :matchId LIMIT 1")
    suspend fun getById(matchId: String): SavedMatchEntity?

    @Query("DELETE FROM saved_matches WHERE matchId = :matchId")
    suspend fun deleteById(matchId: String)

    @Query("DELETE FROM saved_matches WHERE isFinished = 1")
    suspend fun clearFinishedHistory()
}
