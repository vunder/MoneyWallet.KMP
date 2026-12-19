package ru.alexeystarchikov.moneywallet.preferences.database.domain

import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper.Error

/**
 * Technical context of a failed restore. Holds no wallet contents, only environment and error data.
 */
data class RestoreDiagnostics(
    val error: Error,
    val cause: Throwable?,
    val appVersion: String,
    val appVersionCode: String,
    val os: String,
    /** Blank when the platform cannot tell; the report then has no device line. */
    val device: String,
    val store: String,
    val appDbSchemaVersion: Int,
    /** Null when the size could not be read. */
    val backupSizeBytes: Long?,
    val backupSource: String,
    val timestamp: String,
)

data class SupportEmail(
    val receiver: String,
    val subject: String,
    /** Text to put into the email draft. */
    val body: String,
    /** Full diagnostics, always available. */
    val fullReport: String,
    /** Set when [fullReport] is too long for the draft and must be attached as a .txt file. */
    val attachmentText: String?,
)

object RestoreSupportEmail {
    const val SUPPORT_ADDRESS = "support@money-wallet.net"
    const val MAILTO_BODY_LIMIT = 1800
    const val ATTACHMENT_FILE_NAME = "restore-diagnostics.txt"

    fun compose(diagnostics: RestoreDiagnostics): SupportEmail {
        val environment = environment(diagnostics)
        val full = buildString {
            append(environment)
            diagnostics.cause?.let { cause ->
                appendLine()
                appendLine("Exception chain:")
                generateSequence(cause) { it.cause }.take(32).forEachIndexed { i, t ->
                    appendLine("  #$i ${t::class.simpleName}: ${t.message}")
                }
                appendLine()
                appendLine("Stack trace:")
                appendLine(cause.stackTraceToString())
            }
        }
        val tooLong = full.length > MAILTO_BODY_LIMIT
        val body = if (tooLong)
            "$environment\nFull diagnostics are attached ($ATTACHMENT_FILE_NAME).\n".take(MAILTO_BODY_LIMIT)
        else full
        return SupportEmail(
            receiver = SUPPORT_ADDRESS,
            subject = "Database restore error — ${diagnostics.appVersion}",
            body = body,
            fullReport = full,
            attachmentText = if (tooLong) full else null,
        )
    }

    private fun environment(d: RestoreDiagnostics) = buildString {
        appendLine("Error: ${d.error}")
        d.cause?.let { appendLine("Message: ${it::class.simpleName}: ${it.message}") }
        appendLine("App version: ${d.appVersion} (${d.appVersionCode})")
        appendLine("Store: ${d.store}")
        appendLine("OS: ${d.os}")
        if (d.device.isNotBlank()) appendLine("Device: ${d.device}")
        appendLine("App DB schema version: ${d.appDbSchemaVersion}")
        appendLine("Backup size: ${d.backupSizeBytes?.let { "$it bytes" } ?: "unknown"}")
        appendLine("Backup source: ${d.backupSource}")
        appendLine("Time: ${d.timestamp}")
    }
}
