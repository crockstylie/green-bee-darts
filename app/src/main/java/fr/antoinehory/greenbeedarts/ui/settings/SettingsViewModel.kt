package fr.antoinehory.greenbeedarts.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.antoinehory.greenbeedarts.GreenBeeApplication
import fr.antoinehory.greenbeedarts.data.audio.PubSoundEvent
import fr.antoinehory.greenbeedarts.data.preferences.UserPreferences
import fr.antoinehory.greenbeedarts.domain.model.BotPace
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as GreenBeeApplication
    private val prefs = app.preferencesRepository
    private val soundEngine = app.soundEngine
    private val haptics = app.haptics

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

    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch {
        soundEngine.enabled = enabled
        prefs.setSoundEnabled(enabled)
    }

    fun setSoundVolume(value: Float) = viewModelScope.launch {
        soundEngine.volume = value
        prefs.setSoundVolume(value)
    }

    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch {
        haptics.enabled = enabled
        prefs.setHapticsEnabled(enabled)
    }

    fun setHapticOnlyPubMode(enabled: Boolean) = viewModelScope.launch {
        soundEngine.hapticOnlyPubMode = enabled
        prefs.setHapticOnlyPubMode(enabled)
    }

    fun setReduceAnimations(enabled: Boolean) = viewModelScope.launch {
        prefs.setReduceAnimations(enabled)
    }

    fun setPreferredDouble(doubleNumber: Int) = viewModelScope.launch {
        prefs.setPreferredDouble(doubleNumber)
    }

    fun setAppLanguage(languageTag: String) = viewModelScope.launch {
        prefs.setAppLanguage(languageTag)
    }

    /** Déclenche un essai sonore (cloche de pub) + haptique calibré avec les réglages courants. */
    fun testAudioAndHaptics() {
        val current = uiState.value
        soundEngine.enabled = current.soundEnabled
        soundEngine.volume = current.soundVolume
        soundEngine.hapticOnlyPubMode = current.hapticOnlyPubMode
        haptics.enabled = current.hapticsEnabled
        soundEngine.play(PubSoundEvent.PUB_BELL)
        haptics.trigger(PubSoundEvent.PUB_BELL)
    }
}
