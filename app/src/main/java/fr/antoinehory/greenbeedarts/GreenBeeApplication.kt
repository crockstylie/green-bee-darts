package fr.antoinehory.greenbeedarts

import android.app.Application

/**
 * Point d'entrée applicatif de Green Bee Darts.
 * Prépare l'initialisation des services optionnels (Google Play Jeux v2 au Lot 4).
 */
class GreenBeeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Lot 4 : PlayGamesSdk.initialize(this)
    }
}
