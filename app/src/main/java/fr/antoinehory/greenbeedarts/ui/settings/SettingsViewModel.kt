package fr.antoinehory.greenbeedarts.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.antoinehory.greenbeedarts.GreenBeeApplication
import fr.antoinehory.greenbeedarts.data.preferences.UserPreferences
import fr.antoinehory.greenbeedarts.domain.model.BotPace
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = (application as GreenBeeApplication).preferencesRepository

    val uiState: StateFlow<UserPreferences> = prefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UserPreferences())

    fun setSensorSensitivity(value: Float) = viewModelScope.launch { prefs.setSensorSensitivity(value) }
    fun setTouchOnlyAim(enabled: Boolean) = viewModelScope.launch { prefs.setTouchOnlyAim(enabled) }
    fun setLeftHanded(enabled: Boolean) = viewModelScope.launch { prefs.setLeftHanded(enabled) }
    fun setShowTargetHalo(enabled: Boolean) = viewModelScope.launch { prefs.setShowTargetHalo(enabled) }
    fun setWireBounceEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setWireBounceEnabled(enabled) }
    fun setDartCollisionEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setDartCollisionEnabled(enabled) }
    fun setDefaultDifficulty(difficulty: DifficultyLevel) = viewModelScope.launch { prefs.setDefaultDifficulty(difficulty) }
    fun setBotPace(pace: BotPace) = viewModelScope.launch { prefs.setBotPace(pace) }
    fun setKeepScreenOnScorer(enabled: Boolean) = viewModelScope.launch { prefs.setKeepScreenOnScorer(enabled) }
    fun setKeepScreenOnVirtual(enabled: Boolean) = viewModelScope.launch { prefs.setKeepScreenOnVirtual(enabled) }
    fun setBatteryEcoDimming(enabled: Boolean) = viewModelScope.launch { prefs.setBatteryEcoDimming(enabled) }
}
