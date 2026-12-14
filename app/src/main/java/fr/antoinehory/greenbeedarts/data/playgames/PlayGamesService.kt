package fr.antoinehory.greenbeedarts.data.playgames

import android.app.Activity
import android.content.Intent
import fr.antoinehory.greenbeedarts.domain.achievement.AchievementId
import fr.antoinehory.greenbeedarts.domain.achievement.LeaderboardId
import fr.antoinehory.greenbeedarts.domain.achievement.PlayEventId
import kotlinx.coroutines.flow.StateFlow

/**
 * État réactif observable de la session Google Play Jeux v2.
 */
data class PlayGamesConnectionState(
    val isAuthenticated: Boolean = false,
    val isCheckingAuth: Boolean = false,
    val playerDisplayName: String? = null,
    val lastCloudSyncEpochMs: Long? = null,
    val isSyncingCloud: Boolean = false,
    val lastSyncMessage: String? = null,
    val lastSyncError: String? = null,
)

/**
 * Résultat typé d'une synchronisation de Snapshot Cloud.
 */
sealed interface CloudSyncResult {
    data class Success(val mergedPayload: CloudSavePayload, val syncedAtEpochMs: Long) : CloudSyncResult
    data object NotAuthenticated : CloudSyncResult
    data class Failure(val reason: String) : CloudSyncResult
}

/**
 * Contrat abstrait encapsulant tous les clients Google Play Jeux v2.
 * Permet un fonctionnement 100 % offline gracieux et des tests unitaires sans GMS.
 */
interface PlayGamesService {
    val connectionState: StateFlow<PlayGamesConnectionState>

    /** Vérifie silencieusement l'authentification (aucune popup intrusive). */
    suspend fun checkSilentAuth(activity: Activity): Boolean

    /** Déclenche une connexion interactive sur action explicite de l'utilisateur. */
    suspend fun signInInteractive(activity: Activity): Boolean

    suspend fun unlockAchievement(activity: Activity?, id: AchievementId): Boolean

    suspend fun setAchievementSteps(activity: Activity?, id: AchievementId, steps: Int): Boolean

    suspend fun incrementAchievement(activity: Activity?, id: AchievementId, delta: Int): Boolean

    suspend fun submitLeaderboardScore(activity: Activity?, id: LeaderboardId, score: Long): Boolean

    suspend fun incrementEvent(activity: Activity?, id: PlayEventId, delta: Int): Boolean

    /** Charge le Snapshot distant, fusionne avec [localPayload], sauvegarde et retourne le résultat. */
    suspend fun syncCloudSave(
        activity: Activity,
        localPayload: CloudSavePayload,
    ): CloudSyncResult

    suspend fun getAchievementsIntent(activity: Activity): Intent?

    suspend fun getLeaderboardsIntent(activity: Activity): Intent?

    fun isConfiguredWithRealIds(): Boolean
}
