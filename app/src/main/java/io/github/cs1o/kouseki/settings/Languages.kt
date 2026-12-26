package io.github.cs1o.kouseki.settings

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import java.util.Locale

/** Auswählbare Sprachen. [label] steht bewusst in der jeweiligen Sprache, damit jeder seine findet. */
enum class Language(val tag: String, val label: String) {
    ENGLISH("en", "English"),
    GERMAN("de", "Deutsch"),
    SPANISH("es", "Español"),
    FRENCH("fr", "Français"),
    ITALIAN("it", "Italiano"),
    PORTUGUESE("pt-BR", "Português (Brasil)"),
    POLISH("pl", "Polski"),
    TURKISH("tr", "Türkçe"),
    RUSSIAN("ru", "Русский"),
    ARABIC("ar", "العربية"),
    HINDI("hi", "हिन्दी"),
    JAPANESE("ja", "日本語"),
    KOREAN("ko", "한국어"),
    CHINESE("zh-CN", "简体中文"),
    ;

    val locale: Locale get() = Locale.forLanguageTag(tag)
}

object Languages {

    /** Die gewählte Sprache, sonst die des Systems. Kann die App diese nicht: Englisch. */
    fun resolve(chosen: Language?, system: Locale): Locale = when {
        chosen != null -> chosen.locale
        else -> supported(system)?.let { system } ?: Language.ENGLISH.locale
    }

    /** Vergleicht nur die Sprache, nicht das Land. Ausnahme: traditionelles Chinesisch ist eine andere Schrift. */
    private fun supported(locale: Locale): Language? {
        if (locale.language == "zh" && isTraditionalChinese(locale)) return null
        return Language.entries.firstOrNull { it.locale.language == locale.language }
    }

    private fun isTraditionalChinese(locale: Locale) =
        locale.script == "Hant" || (locale.script.isEmpty() && locale.country in setOf("TW", "HK", "MO"))

    /**
     * Nur die Sprache wird überschrieben, alles andere (Größe, Drehung, Schrift) folgt weiter dem System.
     *
     * Android würde bei einer unbekannten ersten Sprache die zweite aus der Liste des Nutzers nehmen.
     * Gewünscht ist dann immer Englisch, deshalb wird die Sprache hier auch ohne Auswahl gesetzt.
     */
    fun overrideFor(context: Context): Configuration = Configuration().apply {
        setLocale(resolve(SettingsStore.savedLanguage(context), systemLocale(context)))
    }

    private fun systemLocale(context: Context): Locale =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).systemLocales[0]
        } else {
            Resources.getSystem().configuration.locales[0]
        }
}
