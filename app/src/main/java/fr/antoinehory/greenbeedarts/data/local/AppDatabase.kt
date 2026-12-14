package fr.antoinehory.greenbeedarts.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import fr.antoinehory.greenbeedarts.data.local.dao.MatchDao
import fr.antoinehory.greenbeedarts.data.local.dao.RulesFavoriteDao
import fr.antoinehory.greenbeedarts.data.local.dao.StatsDao
import fr.antoinehory.greenbeedarts.data.local.entity.PlayerStatsEntity
import fr.antoinehory.greenbeedarts.data.local.entity.RulesFavoriteEntity
import fr.antoinehory.greenbeedarts.data.local.entity.SavedMatchEntity

/**
 * Base de données locale 100 % offline de Green Bee Darts.
 */
@Database(
    entities = [
        SavedMatchEntity::class,
        PlayerStatsEntity::class,
        RulesFavoriteEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun matchDao(): MatchDao
    abstract fun statsDao(): StatsDao
    abstract fun rulesFavoriteDao(): RulesFavoriteDao

    companion object {
        const val DB_NAME = "green_bee_darts.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME,
                ).build().also { instance = it }
            }
    }
}
