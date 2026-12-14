package fr.antoinehory.greenbeedarts.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import fr.antoinehory.greenbeedarts.domain.model.BotPace
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.greenBeeDataStore: DataStore<Preferences> by preferencesDataStore(name = "green_bee_prefs")

/**
 * Préférences utilisateur locales (DataStore Preferences, 100 % offline).
 */
data class UserPreferences(
    val sensorSensitivity: Float = 1.15f,
    val touchOnlyAim: Boolean = false,
    val leftHanded: Boolean = false,
    val wireBounceEnabled: Boolean = true,
    val dartCollisionEnabled: Boolean = true,
    val keepScreenOnScorer: Boolean = true,
    val keepScreenOnVirtual: Boolean = false,
    val batteryEcoDimming: Boolean = true,
    val botPace: BotPace = BotPace.NORMAL,
    val showTargetHalo: Boolean = true,
    val defaultDifficulty: DifficultyLevel = DifficultyLevel.NORMAL,
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.85f,
    val hapticsEnabled: Boolean = true,
    val hapticOnlyPubMode: Boolean = false,
    val reduceAnimations: Boolean = false,
    val preferredDouble: Int = 16,
    val appLanguage: String = "system",
)

class UserPreferencesRepository(context: Context) {

    private val dataStore = context.applicationContext.greenBeeDataStore

    val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            sensorSensitivity = (prefs[Keys.SENSOR_SENSITIVITY] ?: 1.15f).coerceIn(0.5f, 2.0f),
            touchOnlyAim = prefs[Keys.TOUCH_ONLY_AIM] ?: false,
            leftHanded = prefs[Keys.LEFT_HANDED] ?: false,
            wireBounceEnabled = prefs[Keys.WIRE_BOUNCE] ?: true,
            dartCollisionEnabled = prefs[Keys.DART_COLLISION] ?: true,
            keepScreenOnScorer = prefs[Keys.KEEP_SCREEN_ON_SCORER] ?: true,
            keepScreenOnVirtual = prefs[Keys.KEEP_SCREEN_ON_VIRTUAL] ?: false,
            batteryEcoDimming = prefs[Keys.BATTERY_ECO_DIMMING] ?: true,
            botPace = prefs[Keys.BOT_PACE]?.let { raw -> BotPace.entries.firstOrNull { it.name == raw } }
                ?: BotPace.NORMAL,
            showTargetHalo = prefs[Keys.SHOW_TARGET_HALO] ?: true,
            defaultDifficulty = prefs[Keys.DEFAULT_DIFFICULTY]?.let { raw ->
                DifficultyLevel.entries.firstOrNull { it.name == raw }
            } ?: DifficultyLevel.NORMAL,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            soundVolume = (prefs[Keys.SOUND_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            hapticOnlyPubMode = prefs[Keys.HAPTIC_ONLY_PUB_MODE] ?: false,
            reduceAnimations = prefs[Keys.REDUCE_ANIMATIONS] ?: false,
            preferredDouble = (prefs[Keys.PREFERRED_DOUBLE] ?: 16).takeIf { it in listOf(20, 16, 12, 8, 4, 2) } ?: 16,
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "system",
        )
    }

    suspend fun setSensorSensitivity(value: Float) {
        dataStore.edit { it[Keys.SENSOR_SENSITIVITY] = value.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setTouchOnlyAim(enabled: Boolean) {
        dataStore.edit { it[Keys.TOUCH_ONLY_AIM] = enabled }
    }

    suspend fun setLeftHanded(enabled: Boolean) {
        dataStore.edit { it[Keys.LEFT_HANDED] = enabled }
    }

    suspend fun setWireBounceEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.WIRE_BOUNCE] = enabled }
    }

    suspend fun setDartCollisionEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DART_COLLISION] = enabled }
    }

    suspend fun setKeepScreenOnScorer(enabled: Boolean) {
        dataStore.edit { it[Keys.KEEP_SCREEN_ON_SCORER] = enabled }
    }

    suspend fun setKeepScreenOnVirtual(enabled: Boolean) {
        dataStore.edit { it[Keys.KEEP_SCREEN_ON_VIRTUAL] = enabled }
    }

    suspend fun setBatteryEcoDimming(enabled: Boolean) {
        dataStore.edit { it[Keys.BATTERY_ECO_DIMMING] = enabled }
    }

    suspend fun setBotPace(pace: BotPace) {
        dataStore.edit { it[Keys.BOT_PACE] = pace.name }
    }

    suspend fun setShowTargetHalo(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_TARGET_HALO] = enabled }
    }

    suspend fun setDefaultDifficulty(difficulty: DifficultyLevel) {
        dataStore.edit { it[Keys.DEFAULT_DIFFICULTY] = difficulty.name }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setSoundVolume(value: Float) {
        dataStore.edit { it[Keys.SOUND_VOLUME] = value.coerceIn(0f, 1f) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setHapticOnlyPubMode(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTIC_ONLY_PUB_MODE] = enabled }
    }

    suspend fun setReduceAnimations(enabled: Boolean) {
        dataStore.edit { it[Keys.REDUCE_ANIMATIONS] = enabled }
    }

    suspend fun setPreferredDouble(doubleNumber: Int) {
        dataStore.edit { it[Keys.PREFERRED_DOUBLE] = doubleNumber }
    }

    suspend fun setAppLanguage(languageTag: String) {
        dataStore.edit { it[Keys.APP_LANGUAGE] = languageTag }
    }

    private object Keys {
        val SENSOR_SENSITIVITY = floatPreferencesKey("sensor_sensitivity")
        val TOUCH_ONLY_AIM = booleanPreferencesKey("touch_only_aim")
        val LEFT_HANDED = booleanPreferencesKey("left_handed")
        val WIRE_BOUNCE = booleanPreferencesKey("wire_bounce")
        val DART_COLLISION = booleanPreferencesKey("dart_collision")
        val KEEP_SCREEN_ON_SCORER = booleanPreferencesKey("keep_screen_on_scorer")
        val KEEP_SCREEN_ON_VIRTUAL = booleanPreferencesKey("keep_screen_on_virtual")
        val BATTERY_ECO_DIMMING = booleanPreferencesKey("battery_eco_dimming")
        val BOT_PACE = stringPreferencesKey("bot_pace")
        val SHOW_TARGET_HALO = booleanPreferencesKey("show_target_halo")
        val DEFAULT_DIFFICULTY = stringPreferencesKey("default_difficulty")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HAPTIC_ONLY_PUB_MODE = booleanPreferencesKey("haptic_only_pub_mode")
        val REDUCE_ANIMATIONS = booleanPreferencesKey("reduce_animations")
        val PREFERRED_DOUBLE = intPreferencesKey("preferred_double")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
    }
}
