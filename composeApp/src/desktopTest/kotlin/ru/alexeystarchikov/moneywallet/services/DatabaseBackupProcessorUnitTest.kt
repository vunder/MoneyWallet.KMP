package ru.alexeystarchikov.moneywallet.services

import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.everySuspend
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode.Companion.exactly
import dev.mokkery.verify.VerifyMode.Companion.not
import dev.mokkery.verify
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactory
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageUploader
import ru.alexeystarchikov.moneywallet.cloud.UnauthorizedException
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.cloud.models.QuotaInfo
import ru.alexeystarchikov.moneywallet.cloud.models.UploadResult
import ru.alexeystarchikov.moneywallet.cloud.models.UploadUrl
import ru.alexeystarchikov.moneywallet.domain.DatabaseBackupNotifier
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import kotlinx.datetime.LocalDateTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class DatabaseBackupProcessorUnitTest {
    private val partSize = 327680
    private val notifier = mock<DatabaseBackupNotifier>(MockMode.autofill)
    private val authenticator = mock<AuthLayerWrapper>(MockMode.autofill)
    private val preferences = mock<DatabasePreferenceAccessor>(MockMode.autofill)
    private val uploader = mock<CloudStorageUploader>(MockMode.autofill)
    private val cloudStorageFactory = mock<CloudStorageFactory> {
        everySuspend { getStorage(any()) } returns uploader
    }
    private val fileManager = mock<FileManager>(MockMode.autofill) {
        every { getBackupsFolder() } returns SystemTemporaryDirectory
        every { getFileSize(any()) } calls { (path: String) -> SystemFileSystem.metadataOrNull(Path(path))!!.size }
    }
    private val timeService = mock<TimeService> {
        every { getLocalDateTime() } returns LocalDateTime(2026, 12, 2, 10, 20, 30)
    }
    private val uploadedNames = mutableListOf<String>()

    private val processor = DatabaseBackupProcessor(
        notifier = notifier,
        authenticator = authenticator,
        preferences = preferences,
        cloudStorageFactory = cloudStorageFactory,
        timeService = timeService,
        fileManager = fileManager,
        database = mock(MockMode.autofill),
        reportEnumerator = mock(MockMode.autofill),
        storageProvider = mock(MockMode.autofill),
        syncPreferences = mock(MockMode.autofill),
        preferencesToBackup = emptyList(),
        platform = mock(MockMode.autofill),
        crashLogger = mock(MockMode.autofill)
    )

    private val backupFile = Path(SystemTemporaryDirectory, "backup-test-${Uuid.random()}.sqlite")

    init {
        everySuspend { uploader.getQuota() } returns QuotaInfo(total = 100_000_000, used = 0)
        everySuspend { uploader.createUploadSession(any(), any()) } calls { (_: String, name: String) ->
            uploadedNames += name
            UploadUrl("https://upload/session")
        }
        everySuspend { uploader.uploadBytesToSession(any(), any(), any(), any(), any()) } returns UploadResult(emptyArray())
        everySuspend { preferences.autoBackupAuthProviderFlow } returns flowOf(CloudStorageAuthProvider.Microsoft)
    }

    @AfterTest
    fun cleanup() {
        SystemFileSystem.delete(backupFile, mustExist = false)
    }

    private fun givenBackupFile(size: Int) {
        SystemFileSystem.sink(backupFile).buffered().use { it.write(ByteArray(size)) }
    }

    private suspend fun process(periodic: Boolean = false, authHeader: String? = "Bearer token") =
        processor.process(authHeader, backupFile.toString(), periodic) { Unit }

    @Test
    fun `successful backup uploads the file in parts then deletes it and resets the failure count`() = runTest {
        givenBackupFile(partSize * 2 + 10)

        assertEquals(BackupOutcome.Success, process())

        verifySuspend(exactly(3)) { uploader.uploadBytesToSession(any(), any(), any(), any(), any()) }
        verifySuspend { preferences.setAutoBackupFailures(0) }
        verifySuspend { preferences.setLastBackupDate(LocalDateTime(2026, 12, 2, 10, 20, 30)) }
        assertFalse(SystemFileSystem.exists(backupFile))
    }

    @Test
    fun `automatic backup file name is marked as auto`() = runTest {
        givenBackupFile(10)

        process(periodic = true)

        assertEquals(listOf("2026-12-02-10-20-30-auto.sqlite"), uploadedNames)
    }

    @Test
    fun `manual backup file name has no auto mark`() = runTest {
        givenBackupFile(10)

        process(periodic = false)

        assertEquals(listOf("2026-12-02-10-20-30.sqlite"), uploadedNames)
    }

    @Test
    fun `not enough cloud space ends with quota error and uploads nothing`() = runTest {
        givenBackupFile(1000)
        everySuspend { uploader.getQuota() } returns QuotaInfo(total = 500, used = 0)

        assertEquals(BackupOutcome.QuotaError, process())

        verifySuspend(not) { uploader.createUploadSession(any(), any()) }
        verifySuspend(not) { preferences.setLastBackupDate(any()) }
        verifySuspend { notifier.quotaError(any(), any()) }
        assertFalse(SystemFileSystem.exists(backupFile))
    }

    @Test
    fun `failing to create upload session asks for retry`() = runTest {
        givenBackupFile(10)
        everySuspend { uploader.createUploadSession(any(), any()) } throws IllegalStateException("server down")

        assertEquals(BackupOutcome.Retry, process())
        assertFalse(SystemFileSystem.exists(backupFile))
    }

    @Test
    fun `part failing four times cancels the upload session and asks for retry`() = runTest {
        givenBackupFile(10)
        everySuspend { uploader.uploadBytesToSession(any(), any(), any(), any(), any()) } throws IllegalStateException("boom")

        assertEquals(BackupOutcome.Retry, process())

        verifySuspend(exactly(4)) { uploader.uploadBytesToSession(any(), any(), any(), any(), any()) }
        verifySuspend(not) { preferences.setLastBackupDate(any()) }
        verifySuspend { uploader.cancelUploadSession("https://upload/session") }
        assertFalse(SystemFileSystem.exists(backupFile))
    }

    @Test
    fun `part that fails fewer than four times is resent and backup succeeds`() = runTest {
        givenBackupFile(10)
        var calls = 0
        everySuspend { uploader.uploadBytesToSession(any(), any(), any(), any(), any()) } calls {
            if (++calls < 3) throw IllegalStateException("flaky") else UploadResult(emptyArray())
        }

        assertEquals(BackupOutcome.Success, process())
        assertEquals(3, calls)
    }

    @Test
    fun `no auth header and sign-in fails ends with sign-in error`() = runTest {
        givenBackupFile(10)
        every { authenticator.state } returns flowOf(AuthState.NeedToSignIn)

        assertEquals(BackupOutcome.SignInError, process(authHeader = null))

        verifySuspend { notifier.signinError(any(), any()) }
        verifySuspend(not) { cloudStorageFactory.getStorage(any()) }
    }

    @Test
    fun `no auth header and signed in uses the authenticator header`() = runTest {
        givenBackupFile(10)
        every { authenticator.state } returns flowOf(AuthState.SignedIn)
        every { authenticator.authHeader } returns "Bearer fresh"

        assertEquals(BackupOutcome.Success, process(authHeader = null))

        verifySuspend { cloudStorageFactory.getStorage("Bearer fresh") }
    }

    @Test
    fun `unauthorized response signs out and ends with sign-in error`() = runTest {
        givenBackupFile(10)
        everySuspend { uploader.getQuota() } throws UnauthorizedException("401")
        every { authenticator.signOut() } returns flowOf(true)

        assertEquals(BackupOutcome.SignInError, process())

        verifySuspend { notifier.signinError(any(), any()) }
        assertFalse(SystemFileSystem.exists(backupFile))
    }

    @Test
    fun `cancellation during upload discards the attempt`() = runTest {
        givenBackupFile(10)
        everySuspend { uploader.uploadBytesToSession(any(), any(), any(), any(), any()) } throws CancellationException("expired")

        assertEquals(BackupOutcome.Interrupted, process())

        verifySuspend { uploader.cancelUploadSession("https://upload/session") }
        verify { notifier.cancelled(any(), any()) }
        assertFalse(SystemFileSystem.exists(backupFile))
    }

    @Test
    fun `cancellation while creating upload session shows cancelled notification`() = runTest {
        givenBackupFile(10)
        everySuspend { uploader.createUploadSession(any(), any()) } throws CancellationException("expired")

        process()

        verify { notifier.cancelled(any(), any()) }
    }

    @Test
    fun `cancellation before upload ends as interrupted with cancelled notification`() = runTest {
        givenBackupFile(10)
        everySuspend { uploader.createFolder(any()) } throws CancellationException("expired")

        assertEquals(BackupOutcome.Interrupted, process())

        verify { notifier.cancelled(any(), any()) }
    }

    @Test
    fun `unexpected error ends as failed with an error notification`() = runTest {
        givenBackupFile(10)
        everySuspend { uploader.createFolder(any()) } throws IllegalStateException("weird")

        assertEquals(BackupOutcome.Failed, process())

        verifySuspend(not) { notifier.finish(any(), any(), any()) }
        assertFalse(SystemFileSystem.exists(backupFile))
    }

    @Test
    fun `successful backup shows the finish notification`() = runTest {
        givenBackupFile(10)

        process()

        verifySuspend { notifier.finish(any(), any(), any()) }
        assertTrue(uploadedNames.isNotEmpty())
    }
}
