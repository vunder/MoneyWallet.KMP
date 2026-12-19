package ru.alexeystarchikov.moneywallet.preferences.database.domain

import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper.Error
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RestoreSupportEmailTest {
    private fun diagnostics(
        cause: Throwable? = IllegalStateException("outer", RuntimeException("inner root")),
        device: String = "Pixel 9",
    ) =
        RestoreDiagnostics(
            error = Error.Corrupted,
            cause = cause,
            appVersion = "3.1.4",
            appVersionCode = "314",
            os = "Android 15",
            device = device,
            store = "google",
            appDbSchemaVersion = 42,
            backupSizeBytes = 2048,
            backupSource = "local file",
            timestamp = "2026-12-15T10:00:00Z",
        )

    @Test
    fun subjectContainsAppVersion() {
        assertEquals("Database restore error — 3.1.4", RestoreSupportEmail.compose(diagnostics()).subject)
    }

    @Test
    fun sentToSupport() {
        assertEquals("support@money-wallet.net", RestoreSupportEmail.compose(diagnostics()).receiver)
    }

    @Test
    fun bodyContainsAllDiagnostics() {
        val body = RestoreSupportEmail.compose(diagnostics()).fullReport
        listOf(
            "Corrupted", "outer", "inner root", "Caused by", "IllegalStateException",
            "3.1.4", "314", "Android 15", "Pixel 9", "google", "42", "2048", "local file",
            "2026-12-15T10:00:00Z"
        ).forEach { assertTrue(it in body, "missing '$it' in:\n$body") }
    }

    @Test
    fun bodyWithoutCauseStillHasEnvironment() {
        val body = RestoreSupportEmail.compose(diagnostics(cause = null)).fullReport
        assertTrue("Pixel 9" in body)
    }

    @Test
    fun deviceLineIsLeftOutWhenDeviceIsUnknown() {
        val report = RestoreSupportEmail.compose(diagnostics(cause = null, device = "")).fullReport
        assertFalse("Device:" in report, "unexpected device line in:\n$report")
    }

    @Test
    fun shortReportIsInlinedWithoutAttachment() {
        val email = RestoreSupportEmail.compose(diagnostics(cause = null))
        assertEquals(email.fullReport, email.body)
        assertNull(email.attachmentText)
    }

    @Test
    fun longReportGoesToAttachment() {
        var deep: Throwable = RuntimeException("root")
        repeat(30) { deep = RuntimeException("level $it", deep) }
        val email = RestoreSupportEmail.compose(diagnostics(cause = deep))
        assertTrue(email.body.length <= RestoreSupportEmail.MAILTO_BODY_LIMIT)
        assertNotNull(email.attachmentText)
        assertTrue("level 29" in email.attachmentText)
        assertTrue("Pixel 9" in email.body)
    }
}
