package fr.antoinehory.greenbeedarts.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import fr.antoinehory.greenbeedarts.data.local.entity.PlayerStatsEntity
import fr.antoinehory.greenbeedarts.data.local.entity.RulesFavoriteEntity
import fr.antoinehory.greenbeedarts.data.local.entity.SavedMatchEntity
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatabaseTest {

    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun savedMatch_insertObserveAndDelete() = runBlocking {
        val match = SavedMatchEntity(
            matchId = "m-100",
            sessionType = PlaySessionType.VIRTUAL_DARTS.name,
            mode = "X01",
            title = "501 Double Out",
            playerNamesSummary = "Crock vs Murphy",
            scoresPreview = "Crock: 321 • Murphy: 401",
            winnerName = null,
            isFinished = false,
            payloadJson = "{}",
            updatedAtEpochMs = 1_000L,
        )
        db.matchDao().upsert(match)

        val latest = db.matchDao().observeLatestInProgress().first()
        assertNotNull(latest)
        assertEquals("m-100", latest?.matchId)

        db.matchDao().deleteById("m-100")
        assertNull(db.matchDao().getById("m-100"))
    }

    @Test
    fun stats_keepsVirtualAndScorerStrictlySeparated() = runBlocking {
        db.statsDao().upsert(
            PlayerStatsEntity(
                scope = PlaySessionType.VIRTUAL_DARTS.name,
                matchesPlayed = 5,
                matchesWon = 3,
                count180s = 1,
            ),
        )
        db.statsDao().upsert(
            PlayerStatsEntity(
                scope = PlaySessionType.REAL_BOARD_SCORER.name,
                matchesPlayed = 2,
                matchesWon = 2,
                count180s = 0,
            ),
        )

        val virtual = db.statsDao().getByScope(PlaySessionType.VIRTUAL_DARTS.name)
        val scorer = db.statsDao().getByScope(PlaySessionType.REAL_BOARD_SCORER.name)
        assertEquals(5, virtual?.matchesPlayed)
        assertEquals(2, scorer?.matchesPlayed)

        db.statsDao().resetScope(PlaySessionType.VIRTUAL_DARTS.name)
        assertNull(db.statsDao().getByScope(PlaySessionType.VIRTUAL_DARTS.name))
        assertEquals(2, db.statsDao().getByScope(PlaySessionType.REAL_BOARD_SCORER.name)?.matchesPlayed)
    }

    @Test
    fun favorites_crud() = runBlocking {
        val fav = RulesFavoriteEntity(
            id = "fav-1",
            name = "Friday Pub Night",
            sessionType = PlaySessionType.VIRTUAL_DARTS.name,
            mode = "CUSTOM",
            rulesJson = "{}",
            createdAtEpochMs = 100L,
            updatedAtEpochMs = 200L,
        )
        db.rulesFavoriteDao().upsert(fav)
        val all = db.rulesFavoriteDao().observeAll().first()
        assertEquals(1, all.size)
        assertEquals("Friday Pub Night", all.first().name)

        db.rulesFavoriteDao().deleteById("fav-1")
        assertEquals(0, db.rulesFavoriteDao().observeAll().first().size)
    }
}
