package fr.antoinehory.greenbeedarts.data.preferences

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * Gestionnaire de langue par application (5 langues : en, fr, de, es, pt + défaut système).
 * - API 33+ : utilise [LocaleManager.setApplicationLocales] (synchronisé avec les Paramètres Android).
 * - API 29–32 : persiste la préférence dans SharedPreferences et l'applique via [wrapContext].
 */
object LocaleHelper {

    const val TAG_SYSTEM = "system"
    val SUPPORTED_TAGS = listOf(TAG_SYSTEM, "fr", "en", "de", "es", "pt")

    private const val PREFS_NAME = "green_bee_locale"
    private const val KEY_LANG = "lang_tag"

    fun applyLanguage(context: Context, tag: String) {
        val normalized = if (tag in SUPPORTED_TAGS) tag else TAG_SYSTEM
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, normalized)
            .apply()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val manager = context.getSystemService(LocaleManager::class.java)
            manager?.applicationLocales = if (normalized == TAG_SYSTEM) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(normalized)
            }
        } else if (context is Activity) {
            context.recreate()
        }
    }

    fun currentLanguageTag(context: Context): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            if (locales != null && !locales.isEmpty) {
                val lang = locales.get(0).language
                if (lang in SUPPORTED_TAGS) return lang
            }
            return TAG_SYSTEM
        }
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANG, TAG_SYSTEM) ?: TAG_SYSTEM
    }

    fun wrapContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = base.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANG, TAG_SYSTEM) ?: TAG_SYSTEM
        if (tag == TAG_SYSTEM) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
