package fr.antoinehory.greenbeedarts

import android.app.Application
import fr.antoinehory.greenbeedarts.data.audio.PubHaptics
import fr.antoinehory.greenbeedarts.data.audio.PubSoundEngine
import fr.antoinehory.greenbeedarts.data.local.AppDatabase
import fr.antoinehory.greenbeedarts.data.preferences.UserPreferencesRepository
import fr.antoinehory.greenbeedarts.data.repository.GameRepository

/**
 * Point d'entrée applicatif de Green Bee Darts.
 * Expose les singletons paresseux (Room, DataStore, Audio PCM, Haptique, Repository)
 * sans bloquer le thread UI.
 */
class GreenBeeApplication : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val gameRepository: GameRepository by lazy { GameRepository(database) }
    val soundEngine: PubSoundEngine by lazy { PubSoundEngine(this) }
    val haptics: PubHaptics by lazy { PubHaptics(this) }

    override fun onCreate() {
        super.onCreate()
        // Lot 4 : PlayGamesSdk.initialize(this)
    }

    override fun onTerminate() {
        soundEngine.release()
        super.onTerminate()
    }
}
