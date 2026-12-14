package fr.antoinehory.greenbeedarts.data.playgames

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.SnapshotsClient
import com.google.android.gms.games.snapshot.Snapshot
import com.google.android.gms.games.snapshot.SnapshotMetadataChange
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.domain.achievement.AchievementId
import fr.antoinehory.greenbeedarts.domain.achievement.LeaderboardId
import fr.antoinehory.greenbeedarts.domain.achievement.PlayEventId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Implémentation complète Google Play Jeux v2 (ADR-009, ADR-011) :
 * - Auth silencieuse + profil joueur
 * - 25 Succès (`AchievementsClient`)
 * - 6 Classements (`LeaderboardsClient`)
 * - 8 Événements (`EventsClient`)
 * - Sauvegarde Cloud (`SnapshotsClient`) avec fusion déterministe [CloudSaveMerger]
 * - Blindage IDs : lecture `res/values/games-ids.xml` (compile-time) + fallback Kotlin vérifié
 */
class GooglePlayGamesService(
    context: Context,
) : PlayGamesService {

    private val appContext = context.applicationContext
    private val _connectionState = MutableStateFlow(PlayGamesConnectionState())
    override val connectionState: StateFlow<PlayGamesConnectionState> = _connectionState.asStateFlow()

    private val resolvedAchievementIds: Map<AchievementId, String> by lazy {
        AchievementId.entries.associateWith { resolveGameId(achievementResId(it), it.fallbackPlayGamesId) }
    }
    private val resolvedLeaderboardIds: Map<LeaderboardId, String> by lazy {
        LeaderboardId.entries.associateWith { resolveGameId(leaderboardResId(it), it.fallbackPlayGamesId) }
    }
    private val resolvedEventIds: Map<PlayEventId, String> by lazy {
        PlayEventId.entries.associateWith { resolveGameId(eventResId(it), it.fallbackPlayGamesId) }
    }

    override fun isConfiguredWithRealIds(): Boolean =
        resolvedAchievementIds.values.all { it.startsWith("CgkI") } &&
            resolvedLeaderboardIds.values.all { it.startsWith("CgkI") } &&
            resolvedEventIds.values.all { it.startsWith("CgkI") }

    override suspend fun checkSilentAuth(activity: Activity): Boolean {
        _connectionState.update { it.copy(isCheckingAuth = true, lastSyncError = null) }
        return try {
            val client = PlayGames.getGamesSignInClient(activity)
            val result = client.isAuthenticated.await()
            val authenticated = result.isAuthenticated
            val displayName = if (authenticated) fetchDisplayName(activity) else null
            _connectionState.update {
                it.copy(
                    isAuthenticated = authenticated,
                    isCheckingAuth = false,
                    playerDisplayName = displayName,
                )
            }
            authenticated
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _connectionState.update {
                it.copy(
                    isAuthenticated = false,
                    isCheckingAuth = false,
                    playerDisplayName = null,
                )
            }
            false
        }
    }

    override suspend fun signInInteractive(activity: Activity): Boolean {
        _connectionState.update { it.copy(isCheckingAuth = true, lastSyncError = null) }
        return try {
            val result = PlayGames.getGamesSignInClient(activity).signIn().await()
            val authenticated = result.isAuthenticated
            val displayName = if (authenticated) fetchDisplayName(activity) else null
            _connectionState.update {
                it.copy(
                    isAuthenticated = authenticated,
                    isCheckingAuth = false,
                    playerDisplayName = displayName,
                )
            }
            authenticated
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            _connectionState.update {
                it.copy(
                    isAuthenticated = false,
                    isCheckingAuth = false,
                    lastSyncError = t.localizedMessage,
                )
            }
            false
        }
    }

    override suspend fun unlockAchievement(activity: Activity?, id: AchievementId): Boolean {
        val host = activity ?: return false
        if (!_connectionState.value.isAuthenticated) return false
        val playId = resolvedAchievementIds[id] ?: return false
        return try {
            PlayGames.getAchievementsClient(host).unlockImmediate(playId).await()
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            false
        }
    }

    override suspend fun setAchievementSteps(activity: Activity?, id: AchievementId, steps: Int): Boolean {
        val host = activity ?: return false
        if (!_connectionState.value.isAuthenticated || steps <= 0) return false
        val playId = resolvedAchievementIds[id] ?: return false
        return try {
            PlayGames.getAchievementsClient(host).setStepsImmediate(playId, steps.coerceAtMost(id.targetSteps)).await()
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            false
        }
    }

    override suspend fun incrementAchievement(activity: Activity?, id: AchievementId, delta: Int): Boolean {
        val host = activity ?: return false
        if (!_connectionState.value.isAuthenticated || delta <= 0) return false
        val playId = resolvedAchievementIds[id] ?: return false
        return try {
            PlayGames.getAchievementsClient(host).incrementImmediate(playId, delta).await()
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            false
        }
    }

    override suspend fun submitLeaderboardScore(activity: Activity?, id: LeaderboardId, score: Long): Boolean {
        val host = activity ?: return false
        if (!_connectionState.value.isAuthenticated || score <= 0L) return false
        val playId = resolvedLeaderboardIds[id] ?: return false
        return try {
            PlayGames.getLeaderboardsClient(host).submitScoreImmediate(playId, score).await()
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            false
        }
    }

    override suspend fun incrementEvent(activity: Activity?, id: PlayEventId, delta: Int): Boolean {
        val host = activity ?: return false
        if (!_connectionState.value.isAuthenticated || delta <= 0) return false
        val playId = resolvedEventIds[id] ?: return false
        return try {
            PlayGames.getEventsClient(host).increment(playId, delta)
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            false
        }
    }

    override suspend fun syncCloudSave(
        activity: Activity,
        localPayload: CloudSavePayload,
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        if (!_connectionState.value.isAuthenticated) {
            return@withContext CloudSyncResult.NotAuthenticated
        }

        _connectionState.update { it.copy(isSyncingCloud = true, lastSyncError = null) }
        try {
            val snapshotsClient = PlayGames.getSnapshotsClient(activity)
            var dataOrConflict = snapshotsClient.open(
                CloudSavePayload.SNAPSHOT_NAME,
                true,
                SnapshotsClient.RESOLUTION_POLICY_MANUAL,
            ).await()

            var merged = localPayload
            val nowMs = System.currentTimeMillis()

            var attempts = 0
            while (dataOrConflict.isConflict && attempts < 3) {
                attempts++
                val conflict = dataOrConflict.conflict ?: break
                val basePayload = readPayloadOrEmpty(conflict.snapshot)
                val otherPayload = readPayloadOrEmpty(conflict.conflictingSnapshot)
                merged = CloudSaveMerger.merge(
                    local = CloudSaveMerger.merge(merged, basePayload, nowMs),
                    remote = otherPayload,
                    nowEpochMs = nowMs,
                )
                conflict.snapshot.snapshotContents.writeBytes(CloudSavePayload.encode(merged))
                dataOrConflict = snapshotsClient.resolveConflict(conflict.conflictId, conflict.snapshot).await()
            }

            val targetSnapshot = dataOrConflict.data
            if (targetSnapshot == null) {
                _connectionState.update {
                    it.copy(isSyncingCloud = false, lastSyncError = "Snapshot unavailable")
                }
                return@withContext CloudSyncResult.Failure("Snapshot unavailable")
            }

            val remotePayload = readPayloadOrEmpty(targetSnapshot)
            merged = CloudSaveMerger.merge(merged, remotePayload, nowMs)

            targetSnapshot.snapshotContents.writeBytes(CloudSavePayload.encode(merged))
            val metadataChange = SnapshotMetadataChange.Builder()
                .setDescription("Green Bee Darts profile v${merged.schemaVersion}")
                .build()
            snapshotsClient.commitAndClose(targetSnapshot, metadataChange).await()

            _connectionState.update {
                it.copy(
                    isSyncingCloud = false,
                    lastCloudSyncEpochMs = nowMs,
                    lastSyncError = null,
                )
            }
            CloudSyncResult.Success(mergedPayload = merged, syncedAtEpochMs = nowMs)
        } catch (ce: CancellationException) {
            _connectionState.update { it.copy(isSyncingCloud = false) }
            throw ce
        } catch (t: Throwable) {
            val message = t.localizedMessage ?: t.javaClass.simpleName
            _connectionState.update {
                it.copy(
                    isSyncingCloud = false,
                    lastSyncError = message,
                )
            }
            CloudSyncResult.Failure(message)
        }
    }

    override suspend fun getAchievementsIntent(activity: Activity): Intent? {
        if (!_connectionState.value.isAuthenticated || !isConfiguredWithRealIds()) return null
        return try {
            PlayGames.getAchievementsClient(activity).achievementsIntent.await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
    }

    override suspend fun getLeaderboardsIntent(activity: Activity): Intent? {
        if (!_connectionState.value.isAuthenticated || !isConfiguredWithRealIds()) return null
        return try {
            PlayGames.getLeaderboardsClient(activity).allLeaderboardsIntent.await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
    }

    private suspend fun fetchDisplayName(activity: Activity): String? = try {
        PlayGames.getPlayersClient(activity).currentPlayer.await()?.displayName
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Throwable) {
        null
    }

    private fun readPayloadOrEmpty(snapshot: Snapshot): CloudSavePayload {
        val bytes = runCatching { snapshot.snapshotContents.readFully() }.getOrNull() ?: return CloudSavePayload()
        return CloudSavePayload.decodeOrNull(bytes) ?: CloudSavePayload()
    }

    /**
     * Lit la ressource compile-time `res/values/games-ids.xml` et bascule sur le repli Kotlin vérifié
     * si un split Play Store corrompt ou omet la valeur (ADR-011).
     */
    private fun resolveGameId(resId: Int, fallback: String): String {
        val value = runCatching { appContext.getString(resId) }.getOrNull()?.trim()
        return if (!value.isNullOrBlank() && value.startsWith("CgkI")) value else fallback
    }

    private fun achievementResId(id: AchievementId): Int = when (id) {
        AchievementId.FIRST_POUR -> R.string.achievement_first_pour
        AchievementId.ON_THE_OCHE -> R.string.achievement_on_the_oche
        AchievementId.TON_UP -> R.string.achievement_ton_up
        AchievementId.TON_40 -> R.string.achievement_ton40
        AchievementId.ONE_HUNDRED_AND_EIGHTY -> R.string.achievement_one_hundred_and_eighty
        AchievementId.BEE_STING_BULL -> R.string.achievement_bee_sting_bull
        AchievementId.HAT_TRICK -> R.string.achievement_hat_trick
        AchievementId.TON_CHECKOUT -> R.string.achievement_ton_checkout
        AchievementId.THE_BIG_FISH -> R.string.achievement_the_big_fish
        AchievementId.NINE_DARTER_LEGEND -> R.string.achievement_ninedarter_legend
        AchievementId.ROBIN_HOOD -> R.string.achievement_robin_hood
        AchievementId.CURSE_OF_THE_WIRE -> R.string.achievement_curse_of_the_wire
        AchievementId.CRICKET_MASTER -> R.string.achievement_cricket_master
        AchievementId.WHITE_HORSE -> R.string.achievement_white_horse
        AchievementId.AROUND_THE_PUB -> R.string.achievement_around_the_pub
        AchievementId.SHANGHAI_EXPRESS -> R.string.achievement_shanghai_express
        AchievementId.PUB_KILLER -> R.string.achievement_pub_killer
        AchievementId.UNSCATHED_HALVE_IT -> R.string.achievement_unscathed_halveit
        AchievementId.BOBS_27_SURVIVOR -> R.string.achievement_bobs_27_survivor
        AchievementId.CHALK_KEEPER -> R.string.achievement_chalk_keeper
        AchievementId.BEENNESS_LEGEND -> R.string.achievement_beenness_legend
        AchievementId.STEADY_HAND -> R.string.achievement_steady_hand
        AchievementId.PUB_REGULAR -> R.string.achievement_pub_regular
        AchievementId.A_ROUND_FOR_FRIENDS -> R.string.achievement_a_round_for_friends
        AchievementId.RULE_CONNOISSEUR -> R.string.achievement_rule_connoisseur
    }

    private fun leaderboardResId(id: LeaderboardId): Int = when (id) {
        LeaderboardId.BEST_HIGH_SCORE -> R.string.leaderboard_best_high_score
        LeaderboardId.BEST_501_3DART_AVERAGE -> R.string.leaderboard_best_501_3dart_average
        LeaderboardId.FASTEST_501_DARTS -> R.string.leaderboard_fastest_501_darts
        LeaderboardId.TOTAL_180S -> R.string.leaderboard_total_180s
        LeaderboardId.BOBS_27_HIGH_SCORE -> R.string.leaderboard_bobs_27_high_score
        LeaderboardId.PUB_LEGEND_WINS -> R.string.leaderboard_pub_legend_wins
    }

    private fun eventResId(id: PlayEventId): Int = when (id) {
        PlayEventId.DARTS_THROWN -> R.string.event_darts_thrown
        PlayEventId.MATCHES_COMPLETED -> R.string.event_matches_completed
        PlayEventId.ONE_EIGHTIES_SCORED -> R.string.event_180s_scored
        PlayEventId.BULLSEYES_HIT -> R.string.event_bullseyes_hit
        PlayEventId.CHECKOUTS_COMPLETED -> R.string.event_checkouts_completed
        PlayEventId.WIRE_BOUNCEOUTS -> R.string.event_wire_bounceouts
        PlayEventId.SCORER_MATCHES -> R.string.event_scorer_matches
        PlayEventId.MULTIPLAYER_MATCHES -> R.string.event_multiplayer_matches
    }
}
