import org.gradle.api.Project
import kotlin.text.split

fun Project.runCommand(command: String): String {
    val parts = command.split("\\s".toRegex())
    return providers.exec {
        commandLine(parts)
    }.standardOutput.asText.get().trim()
}

fun Project.getVersionCode(): Int {
    return try {
        val branchName = runCommand("git rev-parse --abbrev-ref HEAD")
        println("branchName: $branchName")
        val codeText = runCommand("git rev-list $branchName --count")
//        val codeText = "git rev-list master --count".runCommand()
//        val codeText = "git rev-list --all --count".runCommand()
        println("codeText: $codeText")
        val versionCode = if (codeText.isNotBlank()) {
            val code = Integer.parseInt(codeText)
            println("code: $code")
            code
        } else {
            1
        }
        versionCode
    } catch (ex: Exception) {
        println(ex)
        1
    }
}

fun Project.getFullVersion(): String {
    return try {
        val versionText = runCommand("git describe --tags --long --exclude=*.*.*")
        println("version: $versionText")
        versionText
    } catch (ex: Exception) {
        println(ex)
        "0.0.1"
    }
}

fun Project.getVersionTag(): String {
    return try {
        val tagText = runCommand("git describe --tags --abbrev=0 --exclude=*.*.*")
        println("tag: $tagText")
        tagText
    } catch (ex: Exception) {
        println(ex)
        "1.0"
    }
}

/** Short version of the line before [versionTag], or null for the first one. */
fun Project.getPreviousVersionTag(versionTag: String): String? = try {
    runCommand("git describe --tags --abbrev=0 --exclude=*.*.* $versionTag^")
} catch (ex: Exception) {
    println(ex)
    null
}

fun Project.getSemanticVersion(): String {
    try {
        val appFullVersion = getFullVersion()
        val index = appFullVersion.indexOfLast { it == '-' }
        val semanticVersion = appFullVersion.take(index).replace('-', '.')
        println("SemanticVersion: $semanticVersion")
        return semanticVersion
    } catch (_: Exception) {
        return "1.0.0"
    }
}

const val copyrightString = "Copyright © 2018-2027"
