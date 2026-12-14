package fr.antoinehory.greenbeedarts.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import fr.antoinehory.greenbeedarts.data.local.dao.AchievementDao
import fr.antoinehory.greenbeedarts.data.local.dao.MatchDao
import fr.antoinehory.greenbeedarts.data.local.dao.PendingPlayEventDao
import fr.antoinehory.greenbeedarts.data.local.dao.RulesFavoriteDao
import fr.antoinehory.greenbeedarts.data.local.dao.StatsDao
import fr.antoinehory.greenbeedarts.data.local.entity.AchievementEntity
import fr.antoinehory.greenbeedarts.data.local.entity.PendingPlayEventEntity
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
        AchievementEntity::class,
        PendingPlayEventEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun matchDao(): MatchDao
    abstract fun statsDao(): StatsDao
    abstract fun rulesFavoriteDao(): RulesFavoriteDao
    abstract fun achievementDao(): AchievementDao
    abstract fun pendingPlayEventDao(): PendingPlayEventDao

    companion object {
        const val DB_NAME = "green_bee_darts.db"

        /**
         * Migration explicite v1 → v2 : ajoute les tables Play Jeux (`achievements`,
         * `pending_play_events`), les colonnes records/modes sur `player_stats` et le
         * tombstone `isDeleted` sur `rules_favorites`.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `achievements` (
                        `id` TEXT NOT NULL,
                        `isUnlocked` INTEGER NOT NULL,
                        `unlockedAtEpochMs` INTEGER,
                        `progressSteps` INTEGER NOT NULL,
                        `lifetimeCount` INTEGER NOT NULL,
                        `syncedWithPlayGames` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pending_play_events` (
                        `eventId` TEXT NOT NULL,
                        `pendingDelta` INTEGER NOT NULL,
                        PRIMARY KEY(`eventId`)
                    )
                    """.trimIndent(),
                )
                db.execSQL("ALTER TABLE `player_stats` ADD COLUMN `bestHighScore` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `player_stats` ADD COLUMN `best501ThreeDaX100` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `player_stats` ADD COLUMN `fastest501Darts` INTEGER")
                db.execSQL("ALTER TABLE `player_stats` ADD COLUMN `bobs27HighScore` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `player_stats` ADD COLUMN `pubLegendWins` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `player_stats` ADD COLUMN `wonModesJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `player_stats` ADD COLUMN `unlockedCosmeticsJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `rules_favorites` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME,
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
