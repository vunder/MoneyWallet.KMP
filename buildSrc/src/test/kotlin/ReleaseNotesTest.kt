import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ReleaseNotesTest {
    private val root = createTempDirectory("release-notes").toFile()
    private val notes = ReleaseNotes(root.resolve("notes"), root.resolve("archive"))

    private fun beta(locale: String) = root.resolve("notes/$locale/beta.txt")
    private fun archived(locale: String, version: String) = root.resolve("archive/$locale/$version.txt")
    private fun File.put(text: String) {
        parentFile.mkdirs()
        writeText(text)
    }

    private fun putAll(text: String) = listOf("en-US", "ru-RU", "cs-CZ").forEach { beta(it).put("$text $it") }
    private fun archiveAll(version: String, text: String) =
        listOf("en-US", "ru-RU", "cs-CZ").forEach { archived(it, version).put("$text $it") }

    @AfterTest
    fun cleanup() {
        root.deleteRecursively()
    }

    @Test
    fun `archive stores current notes under the version and empties them`() {
        putAll("New dashboard")

        notes.archive("3.13")

        assertEquals("New dashboard ru-RU", archived("ru-RU", "3.13").readText().trim())
        assertEquals("New dashboard cs-CZ", archived("cs-CZ", "3.13").readText().trim())
        assertEquals("", beta("en-US").readText())
    }

    @Test
    fun `archive with an empty locale changes nothing`() {
        putAll("New dashboard")
        beta("cs-CZ").put(" \n")

        assertFailsWith<IllegalStateException> { notes.archive("3.13") }

        assertEquals("New dashboard en-US", beta("en-US").readText())
        assertTrue(!archived("en-US", "3.13").exists())
    }

    @Test
    fun `check passes with new notes and the previous version archived`() {
        putAll("New")
        archiveAll("3.12", "Old")

        assertEquals(emptyList(), notes.problems(previousVersion = "3.12"))
    }

    @Test
    fun `check reports the locale with empty notes`() {
        putAll("New")
        archiveAll("3.12", "Old")
        beta("ru-RU").put("\n")

        val problems = notes.problems(previousVersion = "3.12")

        assertEquals(1, problems.size)
        assertTrue("ru-RU" in problems.single() && "empty" in problems.single())
    }

    @Test
    fun `check reports the locale without the previous version archived`() {
        putAll("New")
        archiveAll("3.12", "Old")
        archived("cs-CZ", "3.12").delete()

        val problems = notes.problems(previousVersion = "3.12")

        assertEquals(1, problems.size)
        assertTrue("cs-CZ" in problems.single() && "3.12" in problems.single())
    }

    @Test
    fun `check reports notes left over from the previous version`() {
        putAll("New")
        archiveAll("3.12", "Old")
        beta("en-US").put("Old en-US\r\n")

        val problems = notes.problems(previousVersion = "3.12")

        assertEquals(1, problems.size)
        assertTrue("en-US" in problems.single() && "3.12" in problems.single())
    }

    @Test
    fun `bundle has archived versions and current notes by language`() {
        putAll("New")
        archiveAll("3.12", "Old")

        assertEquals(
            mapOf(
                "3.12" to mapOf("en" to "Old en-US", "ru" to "Old ru-RU", "cs" to "Old cs-CZ"),
                "3.13" to mapOf("en" to "New en-US", "ru" to "New ru-RU", "cs" to "New cs-CZ")
            ),
            notes.bundle("3.13")
        )
    }

    @Test
    fun `bundle has no entry for a current version without notes`() {
        listOf("en-US", "ru-RU", "cs-CZ").forEach { beta(it).put("") }
        archiveAll("3.13", "Old")

        assertEquals(setOf("3.13"), notes.bundle("3.14").keys)
    }

    @Test
    fun `generated source escapes Kotlin string syntax`() {
        val source = releaseNotesSource(mapOf("3.12" to mapOf("en" to "Tap \"<\"\nCosts $5 \\ more")))

        assertTrue("""Tap \"<\"\nCosts \$5 \\ more""" in source, source)
    }
}
