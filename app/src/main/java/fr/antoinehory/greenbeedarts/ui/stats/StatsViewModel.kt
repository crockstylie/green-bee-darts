package fr.antoinehory.greenbeedarts.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.antoinehory.greenbeedarts.GreenBeeApplication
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

data class StatsUiState(
    val filter: StatsScopeFilter = StatsScopeFilter.VIRTUAL,
    val virtualStats: ScopeStatsSummary = ScopeStatsSummary(PlaySessionType.VIRTUAL_DARTS),
    val scorerStats: ScopeStatsSummary = ScopeStatsSummary(PlaySessionType.REAL_BOARD_SCORER),
    val finishedMatches: List<SavedMatchSummary> = emptyList(),
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as GreenBeeApplication).gameRepository
    private val filterFlow = MutableStateFlow(StatsScopeFilter.VIRTUAL)

    val uiState: StateFlow<StatsUiState> = combine(
        filterFlow,
        repo.observeStats(PlaySessionType.VIRTUAL_DARTS),
        repo.observeStats(PlaySessionType.REAL_BOARD_SCORER),
        repo.observeFinishedMatches(),
    ) { filter, virtual, scorer, history ->
        StatsUiState(
            filter = filter,
            virtualStats = virtual,
            scorerStats = scorer,
            finishedMatches = history,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), StatsUiState())

    fun selectFilter(filter: StatsScopeFilter) {
        filterFlow.value = filter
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
}
