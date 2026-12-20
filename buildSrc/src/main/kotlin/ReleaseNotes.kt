import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File

const val STORE_RELEASE_NOTES_PATH = "androidApp/src/google/play/release-notes"
const val RELEASE_NOTES_ARCHIVE_PATH = "release-notes-archive"

/**
 * "What's new" texts.
 *
 * @param notesDir store notes of the current Short version, `<locale>/beta.txt`
 * @param archiveDir notes of the past Short versions, `<locale>/<version>.txt`
 */
class ReleaseNotes(private val notesDir: File, private val archiveDir: File) {
    private fun current(locale: String) = notesDir.resolve("$locale/beta.txt")
    private fun archived(locale: String, version: String) = archiveDir.resolve("$locale/$version.txt")

    /** Moves the current notes to the archive as [version]. */
    fun archive(version: String) {
        val empty = LANGUAGES.keys.filter { current(it).notes().isEmpty() }
        check(empty.isEmpty()) { "Nothing to archive as $version, beta.txt is empty: $empty" }
        LANGUAGES.keys.forEach { locale ->
            archived(locale, version).apply { parentFile.mkdirs() }
                .writeText(current(locale).notes() + "\n")
            current(locale).writeText("")
        }
    }

    /** What is wrong with the current notes before publishing; empty when all is fine. */
    fun problems(previousVersion: String): List<String> = LANGUAGES.keys.mapNotNull { locale ->
        val currentNotes = current(locale).notes()
        val previousNotes = archived(locale, previousVersion).notes()
        when {
            currentNotes.isEmpty() -> "$locale: beta.txt is empty"
            previousNotes.isEmpty() -> "$locale: $previousVersion is not archived"
            currentNotes == previousNotes -> "$locale: beta.txt still has the notes of $previousVersion"
            else -> null
        }
    }

    /** Short version -> language -> notes. */
    fun bundle(version: String): Map<String, Map<String, String>> {
        val result = sortedMapOf<String, MutableMap<String, String>>()
        LANGUAGES.forEach { (locale, language) ->
            val texts = archiveDir.resolve(locale).listFiles { file -> file.extension == "txt" }.orEmpty()
                .associateTo(mutableMapOf()) { it.nameWithoutExtension to it.notes() }
            current(locale).notes().takeIf { it.isNotEmpty() }?.let { texts[version] = it }
            texts.forEach { (key, text) -> result.getOrPut(key) { linkedMapOf() }[language] = text }
        }
        return result
    }

    private fun File.notes(): String = if (exists()) readText().replace("\r\n", "\n").trim() else ""

    private companion object {
        val LANGUAGES = linkedMapOf("en-US" to "en", "ru-RU" to "ru", "cs-CZ" to "cs")
    }
}

fun releaseNotesSource(notes: Map<String, Map<String, String>>): String = buildString {
    appendLine("package ru.alexeystarchikov.moneywallet.whatsNew.data")
    appendLine()
    appendLine("// Generated from release-notes-archive and beta.txt")
    appendLine("internal val bundledReleaseNotes: Map<String, Map<String, String>> = mapOf(")
    notes.forEach { (version, texts) ->
        appendLine("    \"$version\" to mapOf(")
        texts.forEach { (language, text) -> appendLine("        \"$language\" to \"${text.escaped()}\",") }
        appendLine("    ),")
    }
    appendLine(")")
}

private fun String.escaped() = replace("\\", "\\\\")
    .replace("\"", "\\\"")
    .replace("$", "\\$")
    .replace("\n", "\\n")

@DisableCachingByDefault(because = "Moves source files")
abstract class ArchiveReleaseNotesTask : DefaultTask() {
    @get:Internal
    abstract val notesDir: DirectoryProperty

    @get:Internal
    abstract val archiveDir: DirectoryProperty

    @get:Input
    abstract val version: Property<String>

    @TaskAction
    fun run() {
        ReleaseNotes(notesDir.get().asFile, archiveDir.get().asFile).archive(version.get())
        logger.lifecycle("Archived release notes as ${version.get()}")
    }
}

@DisableCachingByDefault(because = "Fast check without outputs")
abstract class CheckReleaseNotesTask : DefaultTask() {
    @get:Internal
    abstract val notesDir: DirectoryProperty

    @get:Internal
    abstract val archiveDir: DirectoryProperty

    @get:Input
    abstract val previousVersion: Property<String>

    @TaskAction
    fun run() {
        val problems = ReleaseNotes(notesDir.get().asFile, archiveDir.get().asFile)
            .problems(previousVersion.get())
        if (problems.isNotEmpty())
            throw GradleException("Release notes are not ready:\n" + problems.joinToString("\n"))
    }
}

@DisableCachingByDefault(because = "Cheaper to run than to cache")
abstract class GenerateReleaseNotesTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val notesDir: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val archiveDir: DirectoryProperty

    @get:Input
    abstract val version: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun run() {
        val notes = ReleaseNotes(notesDir.get().asFile, archiveDir.get().asFile).bundle(version.get())
        outputDir.get().asFile.resolve("BundledReleaseNotes.kt").writeText(releaseNotesSource(notes))
    }
}
