package fr.antoinehory.greenbeedarts.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import fr.antoinehory.greenbeedarts.data.local.entity.RulesFavoriteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RulesFavoriteDao {
    @Query("SELECT * FROM rules_favorites WHERE isDeleted = 0 ORDER BY updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<RulesFavoriteEntity>>

    @Query("SELECT * FROM rules_favorites")
    suspend fun getAllIncludingDeleted(): List<RulesFavoriteEntity>

    @Query("SELECT * FROM rules_favorites WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RulesFavoriteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(favorite: RulesFavoriteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(favorites: List<RulesFavoriteEntity>)

    @Query("UPDATE rules_favorites SET isDeleted = 1, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun markDeleted(id: String, updatedAt: Long)

    @Query("DELETE FROM rules_favorites WHERE id = :id")
    suspend fun deleteById(id: String)
}
