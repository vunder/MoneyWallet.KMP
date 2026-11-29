package ru.alexeystarchikov.moneywallet.synchronization.data.service

/**
 * Generic passwords in the macOS login keychain via `/usr/bin/security -i`.
 * Commands go through stdin, so secrets never show up in the process list.
 */
internal class MacKeychain(
    private val service: String,
    private val runSecurity: (String) -> String? = ::runSecurityCommand
) {
    init { require(SAFE_VALUE.matches(service)) }

    fun get(account: String): String? =
        runSecurity("find-generic-password -s $service -a $account -w")?.trim()?.ifEmpty { null }

    fun set(account: String, value: String) {
        // values are written unquoted into a command line: allow JWT / Apple token characters only
        require(SAFE_VALUE.matches(value)) { "Unsupported characters in keychain value" }
        runSecurity("add-generic-password -U -s $service -a $account -w $value")
        check(get(account) == value) { "Keychain write failed" }
    }

    fun remove(account: String) {
        runSecurity("delete-generic-password -s $service -a $account")
    }

    companion object {
        private val SAFE_VALUE = Regex("[A-Za-z0-9._\\-]+")

        val isAvailable: Boolean
            get() = System.getProperty("os.name").startsWith("Mac") && java.io.File("/usr/bin/security").canExecute()
    }
}

/** stdout of the command, or null when it failed (for example, item not found). */
private fun runSecurityCommand(command: String): String? {
    val process = ProcessBuilder("/usr/bin/security", "-i")
        .redirectError(ProcessBuilder.Redirect.DISCARD)
        .start()
    process.outputStream.bufferedWriter().use { it.write(command); it.newLine() }
    val out = process.inputStream.bufferedReader().readText()
    return if (process.waitFor() == 0) out else null
}
