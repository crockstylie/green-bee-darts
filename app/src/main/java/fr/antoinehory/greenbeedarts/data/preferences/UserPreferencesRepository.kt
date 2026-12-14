package fr.antoinehory.greenbeedarts.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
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
    }
}
