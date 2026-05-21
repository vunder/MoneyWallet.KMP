import org.gradle.api.Project
import kotlin.text.split

fun Project.runCommand(command: String): String {
    val parts = command.split("\\s".toRegex())
    return providers.exec {
        commandLine(parts)
    }.standardOutput.asText.get().trim()
}

private var versionCode: Int = -1

fun Project.getVersionCode(): Int {
    return try {
        if (versionCode < 0) {
            val branchName = runCommand("git rev-parse --abbrev-ref HEAD")
            println("branchName: $branchName")
            val codeText = runCommand("git rev-list $branchName --count")
//        val codeText = "git rev-list master --count".runCommand()
//        val codeText = "git rev-list --all --count".runCommand()
            println("codeText: $codeText")
            versionCode = if (codeText.isNotBlank()) {
                val code = Integer.parseInt(codeText)
                println("code: $code")
                code
            } else {
                1
            }
        }
        versionCode
    } catch (ex: Exception) {
        println(ex)
        1
    }
}

private var fullVersion = ""

fun Project.getFullVersion(): String {
    return try {
        if (fullVersion.isEmpty()) {
            val tagText = runCommand("git describe --tags --long")
            println("version: $tagText")
            fullVersion = tagText
        }
        fullVersion
    } catch (ex: Exception) {
        println(ex)
        "0.0.1"
    }
}

private var versionTag = ""

fun Project.getVersionTag(): String {
    return try {
        if (versionTag.isEmpty()) {
            val tagText = runCommand("git describe --tags --abbrev=0")
            println("tag: $tagText")
            versionTag = tagText
        }
        versionTag
    } catch (ex: Exception) {
        println(ex)
        "1.0"
    }
}

private var semanticVersion = ""

fun Project.getSemanticVersion(): String {
    try {
        if (semanticVersion.isEmpty()) {
            val appFullVersion = getFullVersion()
            val index = appFullVersion.indexOfLast { it == '-' }
            semanticVersion = appFullVersion.take(index).replace('-', '.')
            println("SemanticVersion: $semanticVersion")
        }
        return semanticVersion
    } catch (_: Exception) {
        return "1.0.0"
    }
}

const val copyrightString = "Copyright © 2018-2026"
