package fr.antoinehory.greenbeedarts

import android.app.Application
import fr.antoinehory.greenbeedarts.data.local.AppDatabase
import fr.antoinehory.greenbeedarts.data.preferences.UserPreferencesRepository
import fr.antoinehory.greenbeedarts.data.repository.GameRepository

/**
 * Point d'entrée applicatif de Green Bee Darts.
 * Expose les singletons paresseux (Room, DataStore, Repository) sans bloquer le thread UI.
 */
class GreenBeeApplication : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val gameRepository: GameRepository by lazy { GameRepository(database) }

    override fun onCreate() {
        super.onCreate()
        // Lot 4 : PlayGamesSdk.initialize(this)
    }
}
