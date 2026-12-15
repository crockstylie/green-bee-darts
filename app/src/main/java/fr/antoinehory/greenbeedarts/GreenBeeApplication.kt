package fr.antoinehory.greenbeedarts

import android.app.Application
import com.google.android.gms.games.PlayGamesSdk
import fr.antoinehory.greenbeedarts.data.audio.PubHaptics
import fr.antoinehory.greenbeedarts.data.audio.PubSoundEngine
import fr.antoinehory.greenbeedarts.data.local.AppDatabase
import fr.antoinehory.greenbeedarts.data.multiplayer.MultiplayerSessionController
import fr.antoinehory.greenbeedarts.data.multiplayer.NearbyTransport
import fr.antoinehory.greenbeedarts.data.playgames.GooglePlayGamesService
import fr.antoinehory.greenbeedarts.data.playgames.PlayGamesService
import fr.antoinehory.greenbeedarts.data.preferences.UserPreferencesRepository
import fr.antoinehory.greenbeedarts.data.repository.GameRepository
import fr.antoinehory.greenbeedarts.domain.achievement.AchievementProgress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Point d'entrée applicatif de Green Bee Darts.
 * Expose les singletons paresseux (Room, DataStore, Audio PCM, Haptique, PGS v2, Nearby, Repository)
 * sans bloquer le thread UI.
 */
class GreenBeeApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val playGamesService: PlayGamesService by lazy { GooglePlayGamesService(this) }
    val gameRepository: GameRepository by lazy { GameRepository(database, playGamesService) }
    val soundEngine: PubSoundEngine by lazy { PubSoundEngine(this) }
    val haptics: PubHaptics by lazy { PubHaptics(this) }
    val multiplayerController: MultiplayerSessionController by lazy {
        MultiplayerSessionController(
            transport = NearbyTransport(this),
            scope = appScope,
        )
    }

    private val _achievementToasts = MutableSharedFlow<AchievementProgress>(extraBufferCapacity = 16)
    val achievementToasts: SharedFlow<AchievementProgress> = _achievementToasts.asSharedFlow()

    fun emitAchievementToasts(unlocked: List<AchievementProgress>) {
        unlocked.forEach { _achievementToasts.tryEmit(it) }
    }

    override fun onCreate() {
        super.onCreate()
        // Initialisation Google Play Jeux v2 protégée pour appareils/émulateurs sans Play Services
        runCatching { PlayGamesSdk.initialize(this) }
    }

    override fun onTerminate() {
        soundEngine.release()
        super.onTerminate()
    }
}
