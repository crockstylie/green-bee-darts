package fr.antoinehory.greenbeedarts.data.multiplayer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Résout dynamiquement les permissions d'exécution requises par Google Nearby Connections
 * selon la version d'Android (zéro localisation GPS requise à partir d'Android 12 / API 31).
 */
object NearbyPermissions {

    /**
     * Liste exhaustive des permissions Nearby à demander pour la version d'API courante.
     */
    fun requiredPermissions(): List<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_SCAN)
            add(Manifest.permission.BLUETOOTH_CONNECT)
            add(Manifest.permission.BLUETOOTH_ADVERTISE)
        } else {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
    }

    /**
     * Indique si toutes les permissions Nearby nécessaires sont accordées.
     */
    fun hasAllPermissions(context: Context): Boolean =
        requiredPermissions().all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }

    /**
     * Retourne la liste des permissions Nearby manquantes.
     */
    fun missingPermissions(context: Context): List<String> =
        requiredPermissions().filter { permission ->
            ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
        }
}
