package fr.antoinehory.greenbeedarts.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import fr.antoinehory.greenbeedarts.data.local.entity.PlayerStatsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StatsDao {
    @Query("SELECT * FROM player_stats WHERE scope = :scope LIMIT 1")
    fun observeByScope(scope: String): Flow<PlayerStatsEntity?>

    @Query("SELECT * FROM player_stats WHERE scope = :scope LIMIT 1")
    suspend fun getByScope(scope: String): PlayerStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stats: PlayerStatsEntity)

    @Query("DELETE FROM player_stats WHERE scope = :scope")
    suspend fun resetScope(scope: String)

    @Query("DELETE FROM player_stats")
    suspend fun resetAll()
}
