package ru.alexeystarchikov.moneywallet.whatsNew.data

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.whatsNew.domain.VersionNotes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReleaseNotesReaderUnitTest {
    private fun platform(language: String): Platform =
        mock(MockMode.autofill) { every { this@mock.language } returns language }

    private val notes = mapOf(
        "3.10" to mapOf("en" to "Ten", "ru" to "Десять"),
        "3.9" to mapOf("en" to "Nine")
    )

    @Test
    fun `versions are sorted as numbers with the newest first`() {
        val result = ReleaseNotesReader(platform("en"), notes).all()

        assertEquals(listOf(VersionNotes("3.10", "Ten"), VersionNotes("3.9", "Nine")), result)
    }

    @Test
    fun `notes are in the app language or in English when there is no translation`() {
        assertEquals(listOf("Десять", "Nine"), ReleaseNotesReader(platform("ru"), notes).all().map { it.text })
        assertEquals(listOf("Ten", "Nine"), ReleaseNotesReader(platform("de"), notes).all().map { it.text })
    }

    @Test
    fun `app has notes of past versions in every supported language`() {
        val english = ReleaseNotesReader(platform("en")).all().associate { it.version to it.text }
        listOf("ru", "cs").forEach { language ->
            val translated = ReleaseNotesReader(platform(language)).all().associate { it.version to it.text }
            listOf("3.7", "3.8", "3.9", "3.10", "3.11", "3.12").forEach { version ->
                assertTrue(!english[version].isNullOrBlank(), "en $version")
                assertTrue(!translated[version].isNullOrBlank(), "$language $version")
                assertTrue(translated[version] != english[version], "$language $version is not translated")
            }
        }
        assertTrue("Budgets are now shown in account projection results" in english.getValue("3.7"))
    }
}
