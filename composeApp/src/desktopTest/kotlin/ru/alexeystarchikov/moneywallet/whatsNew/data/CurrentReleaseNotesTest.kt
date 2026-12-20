package ru.alexeystarchikov.moneywallet.whatsNew.data

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Platform
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks the notes bundled by the real build against the store files they come from. */
class CurrentReleaseNotesTest {
    private fun storeNotes(locale: String) =
        File("../androidApp/src/google/play/release-notes/$locale/beta.txt")
            .readText().replace("\r\n", "\n").trim()

    private fun bundledNotes(language: String): String? {
        val platform = mock<Platform>(MockMode.autofill) { every { this@mock.language } returns language }
        return ReleaseNotesReader(platform).all().find { it.version == BuildKonfig.ShortVersion }?.text
    }

    @Test
    fun `app has notes of the current version in every supported language`() {
        val expected = mapOf("en" to "en-US", "ru" to "ru-RU", "cs" to "cs-CZ").mapValues { storeNotes(it.value) }
        // Empty from archiving the previous version until the first notes of the new one
        if (expected.values.all { it.isEmpty() }) return

        expected.forEach { (language, text) ->
            assertEquals(text, bundledNotes(language), "$language ${BuildKonfig.ShortVersion}")
        }
    }
}
