package fr.antoinehory.greenbeedarts.ui.stats

import android.app.Activity
import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.antoinehory.greenbeedarts.GreenBeeApplication
import fr.antoinehory.greenbeedarts.data.playgames.CloudSyncResult
import fr.antoinehory.greenbeedarts.data.playgames.PlayGamesConnectionState
import fr.antoinehory.greenbeedarts.domain.achievement.AchievementProgress
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.SavedMatchSummary
import fr.antoinehory.greenbeedarts.domain.model.ScopeStatsSummary
import fr.antoinehory.greenbeedarts.domain.model.StatsScopeFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StatsMainTab {
    STATS,
    ACHIEVEMENTS,
}

enum class AchievementFilter {
    ALL,
    UNLOCKED,
    SECRETS,
    IN_PROGRESS,
}

data class StatsUiState(
    val activeTab: StatsMainTab = StatsMainTab.STATS,
    val filter: StatsScopeFilter = StatsScopeFilter.VIRTUAL,
    val achievementFilter: AchievementFilter = AchievementFilter.ALL,
    val virtualStats: ScopeStatsSummary = ScopeStatsSummary(PlaySessionType.VIRTUAL_DARTS),
    val scorerStats: ScopeStatsSummary = ScopeStatsSummary(PlaySessionType.REAL_BOARD_SCORER),
    val finishedMatches: List<SavedMatchSummary> = emptyList(),
    val achievements: List<AchievementProgress> = emptyList(),
    val playGamesState: PlayGamesConnectionState = PlayGamesConnectionState(),
    val cloudSyncFeedback: String? = null,
) {
    val unlockedCount: Int get() = achievements.count { it.isUnlocked }
    val earnedXp: Int get() = achievements.filter { it.isUnlocked }.sumOf { it.id.xpPoints }
    val pendingSyncCount: Int get() = achievements.count { !it.syncedWithPlayGames }
}

private data class StatsCoreData(
    val virtual: ScopeStatsSummary,
    val scorer: ScopeStatsSummary,
    val history: List<SavedMatchSummary>,
    val achievements: List<AchievementProgress>,
)

private data class StatsControls(
    val activeTab: StatsMainTab,
    val filter: StatsScopeFilter,
    val achievementFilter: AchievementFilter,
    val feedback: String?,
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as GreenBeeApplication
    private val repo = app.gameRepository
    private val pgs = app.playGamesService

    private val activeTabFlow = MutableStateFlow(StatsMainTab.STATS)
    private val filterFlow = MutableStateFlow(StatsScopeFilter.VIRTUAL)
    private val achievementFilterFlow = MutableStateFlow(AchievementFilter.ALL)
    private val feedbackFlow = MutableStateFlow<String?>(null)

    private val coreDataFlow = combine(
        repo.observeStats(PlaySessionType.VIRTUAL_DARTS),
        repo.observeStats(PlaySessionType.REAL_BOARD_SCORER),
        repo.observeFinishedMatches(),
        repo.observeAchievements(),
    ) { virtual, scorer, history, achievements ->
        StatsCoreData(virtual, scorer, history, achievements)
    }

    private val controlsFlow = combine(
        activeTabFlow,
        filterFlow,
        achievementFilterFlow,
        feedbackFlow,
    ) { tab, filter, achFilter, feedback ->
        StatsControls(tab, filter, achFilter, feedback)
    }

    val uiState: StateFlow<StatsUiState> = combine(
        coreDataFlow,
        controlsFlow,
        pgs.connectionState,
    ) { core, controls, pgsState ->
        StatsUiState(
            activeTab = controls.activeTab,
            filter = controls.filter,
            achievementFilter = controls.achievementFilter,
            virtualStats = core.virtual,
            scorerStats = core.scorer,
            finishedMatches = core.history,
            achievements = core.achievements,
            playGamesState = pgsState,
            cloudSyncFeedback = controls.feedback,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), StatsUiState())

    fun selectTab(tab: StatsMainTab) {
        activeTabFlow.value = tab
    }

    fun selectFilter(filter: StatsScopeFilter) {
        filterFlow.value = filter
    }

    fun selectAchievementFilter(filter: AchievementFilter) {
        achievementFilterFlow.value = filter
    }

    fun resetSelectedStats() = viewModelScope.launch {
        val target = when (filterFlow.value) {
            StatsScopeFilter.VIRTUAL -> PlaySessionType.VIRTUAL_DARTS
            StatsScopeFilter.SCORER -> PlaySessionType.REAL_BOARD_SCORER
            StatsScopeFilter.COMPARISON -> null
        }
        repo.resetStats(target)
    }

    fun clearHistory() = viewModelScope.launch {
        repo.clearFinishedHistory()
    }

    fun signInAndSync(activity: Activity) = viewModelScope.launch {
        val signedIn = pgs.signInInteractive(activity)
        if (signedIn) {
            syncCloud(activity)
        } else {
            feedbackFlow.value = "offline"
        }
    }

    fun syncCloud(activity: Activity) = viewModelScope.launch {
        feedbackFlow.value = null
        when (val res = repo.syncCloudSave(activity)) {
            is CloudSyncResult.Success -> feedbackFlow.value = "ok"
            CloudSyncResult.NotAuthenticated -> feedbackFlow.value = "offline"
            is CloudSyncResult.Failure -> feedbackFlow.value = "error:${res.reason}"
        }
    }

    fun openNativeAchievements(activity: Activity, onIntent: (Intent) -> Unit) = viewModelScope.launch {
        if (!pgs.connectionState.value.isAuthenticated) {
            if (!pgs.signInInteractive(activity)) return@launch
        }
        pgs.getAchievementsIntent(activity)?.let(onIntent)
    }

    fun openNativeLeaderboards(activity: Activity, onIntent: (Intent) -> Unit) = viewModelScope.launch {
        if (!pgs.connectionState.value.isAuthenticated) {
            if (!pgs.signInInteractive(activity)) return@launch
        }
        pgs.getLeaderboardsIntent(activity)?.let(onIntent)
    }
}
