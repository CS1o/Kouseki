package io.github.cs1o.kouseki

import io.github.cs1o.kouseki.settings.Language
import io.github.cs1o.kouseki.settings.Languages
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class LanguagesTest {

    private fun resolved(chosen: Language?, system: String) =
        Languages.resolve(chosen, Locale.forLanguageTag(system)).toLanguageTag()

    @Test fun followsTheSystem() {
        assertEquals("de-DE", resolved(null, "de-DE"))
        assertEquals("fr-CA", resolved(null, "fr-CA"))
        assertEquals("pt-PT", resolved(null, "pt-PT"))
    }

    @Test fun unknownLanguageBecomesEnglish() {
        assertEquals("en", resolved(null, "sv-SE"))
        assertEquals("en", resolved(null, "gsw-CH"))
    }

    @Test fun traditionalChineseBecomesEnglish() {
        assertEquals("en", resolved(null, "zh-TW"))
        assertEquals("en", resolved(null, "zh-Hant-HK"))
        assertEquals("zh-Hans-CN", resolved(null, "zh-Hans-CN"))
        assertEquals("zh-CN", resolved(null, "zh-CN"))
    }

    @Test fun choiceBeatsTheSystem() = assertEquals("ja", resolved(Language.JAPANESE, "de-DE"))
}
