package com.reau.app.settings

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A escolha de idioma: como uma etiqueta de idioma do Android vira uma das cinco opcoes do app (Auto e os quatro idiomas). */
class AppLanguagesTest {
    @Test
    fun `qualquer portugues e portugues, em qualquer caixa`() {
        for (tag in listOf("pt", "pt-BR", "pt-PT", "PT", "pt_BR", "Pt-br")) {
            assertEquals(tag, AppLanguage.PT, AppLanguages.fromTag(tag))
        }
    }

    @Test
    fun `qualquer ingles e ingles`() {
        for (tag in listOf("en", "en-US", "en-GB", "EN", "en_AU")) {
            assertEquals(tag, AppLanguage.EN, AppLanguages.fromTag(tag))
        }
    }

    @Test
    fun `qualquer espanhol e espanhol`() {
        for (tag in listOf("es", "es-CO", "es-ES", "es-419", "ES", "es_MX", "Es-ar")) {
            assertEquals(tag, AppLanguage.ES, AppLanguages.fromTag(tag))
        }
    }

    @Test
    fun `qualquer hindi e hindi`() {
        for (tag in listOf("hi", "hi-IN", "HI", "hi_IN", "Hi-in")) {
            assertEquals(tag, AppLanguage.HI, AppLanguages.fromTag(tag))
        }
    }

    @Test
    fun `o app tem Auto e quatro idiomas, e o hindi e o ultimo`() {
        assertEquals(listOf("", "pt-BR", "en", "es", "hi"), AppLanguage.entries.map { it.tag })
    }

    @Test
    fun `sem etiqueta, ou com um idioma que o app nao tem, vale o do telefone`() {
        for (tag in listOf(null, "", "  ", "\t", "fr-FR", "de", "ja", "zh-Hans", "xx")) {
            assertEquals("'$tag'", AppLanguage.AUTO, AppLanguages.fromTag(tag))
        }
    }

    @Test
    fun `as etiquetas de cada idioma voltam ao mesmo idioma`() {
        for (language in AppLanguage.entries) {
            assertEquals(language, AppLanguages.fromTag(language.tag))
        }
    }

    @Test
    fun `as etiquetas gravadas sao as que o Android entende`() {
        assertEquals("", AppLanguage.AUTO.tag)
        assertEquals("pt-BR", AppLanguage.PT.tag)
        assertEquals("en", AppLanguage.EN.tag)
        assertEquals("es", AppLanguage.ES.tag)
        assertEquals("hi", AppLanguage.HI.tag)
    }

    /** Hemi 6: the garage is in English, so the whole app is; REau's translations stay in res/ for whoever builds them in again. */
    @Test
    fun `Hemi is built, listed and started in English only`() {
        val locales = Regex("""<locale android:name="([^"]+)" />""").findAll(File("src/main/res/xml/locales_config.xml").readText()).map { it.groupValues[1] }.toList()
        assertEquals(listOf("en"), locales)
        assertTrue("localeFilters += \"en\"" in File("build.gradle.kts").readText())
        assertTrue("AppLanguage.EN" in File("src/main/java/com/reau/app/MainActivity.kt").readText())
        assertTrue("no choice of language on the screen", "LanguageGroup" !in File("src/main/java/com/reau/app/ui/SettingsScreen.kt").readText())
    }
}
