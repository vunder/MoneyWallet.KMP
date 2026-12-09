package ru.alexeystarchikov.moneywallet.application

import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDateTime
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactory
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageUploader
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.cloud.models.QuotaInfo
import ru.alexeystarchikov.moneywallet.cloud.models.UploadResult
import ru.alexeystarchikov.moneywallet.cloud.models.UploadUrl
import ru.alexeystarchikov.moneywallet.domain.DatabaseBackupNotifier
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.services.DatabaseBackupProcessor
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

// DatabaseBackupProcessor is final, so the job runs a real one over mocked dependencies
class JVMBackupBackgroundJobUnitTest {
    private val finished = CompletableDeferred<Unit>()
    private val storageRequested = CompletableDeferred<String>()
    private val uploadedNames = mutableListOf<String>()

    private val notifier = mock<DatabaseBackupNotifier>(MockMode.autofill) {
        every { finish(any(), any(), any()) } calls { finished.complete(Unit) }
    }
    private val uploader = mock<CloudStorageUploader>(MockMode.autofill)
    private val cloudStorageFactory = mock<CloudStorageFactory> {
        everySuspend { getStorage(any()) } calls { (header: String) ->
            storageRequested.complete(header)
            uploader
        }
    }
    private val preferences = mock<DatabasePreferenceAccessor>(MockMode.autofill)
    private val fileManager = mock<FileManager>(MockMode.autofill) {
        every { getBackupsFolder() } returns SystemTemporaryDirectory
        every { getFileSize(any()) } calls { (path: String) -> SystemFileSystem.metadataOrNull(Path(path))!!.size }
    }
    private val timeService = mock<TimeService> {
        every { getLocalDateTime() } returns LocalDateTime(2026, 12, 2, 10, 20, 30)
    }

    private val sut = JVMBackupBackgroundJob(
        DatabaseBackupProcessor(
            notifier = notifier,
            authenticator = mock(MockMode.autofill),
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
    )

    private val backupFile = Path(SystemTemporaryDirectory, "jvm-job-test-${Uuid.random()}.sqlite")

    init {
        everySuspend { uploader.getQuota() } returns QuotaInfo(total = 100_000_000, used = 0)
        everySuspend { uploader.createUploadSession(any(), any()) } calls { (_: String, name: String) ->
            uploadedNames += name
            UploadUrl("https://upload/session")
        }
        everySuspend { uploader.uploadBytesToSession(any(), any(), any(), any(), any()) } returns UploadResult(emptyArray())
        everySuspend { preferences.autoBackupAuthProviderFlow } returns flowOf(CloudStorageAuthProvider.Microsoft)
    }

    @BeforeTest
    fun reset() {
        GlobalBus.dropEvent(ShowSnackbarMessageEvent::class)
    }

    @AfterTest
    fun cleanup() {
        SystemFileSystem.delete(backupFile, mustExist = false)
    }

    @Test
    fun `launchOnce with file uploads that file as a manual backup`() = runBlocking {
        SystemFileSystem.sink(backupFile).buffered().use { it.write(ByteArray(10)) }

        sut.launchOnce(backupFile.toString(), "Bearer token")

        withTimeout(5.seconds) { finished.await() }
        assertEquals("Bearer token", storageRequested.await())
        assertEquals(listOf("2026-12-02-10-20-30.sqlite"), uploadedNames)
    }

    @Test
    fun `launchOnce without file starts a backup with the given auth header`() = runBlocking {
        sut.launchOnce("Bearer other")

        assertEquals("Bearer other", withTimeout(5.seconds) { storageRequested.await() })
    }

    @Test
    fun `launchPeriodically tells the user it is not available on desktop`() = runBlocking {
        sut.launchPeriodically(7)

        val event = withTimeoutOrNull(500.milliseconds) {
            GlobalBus.getFlow(ShowSnackbarMessageEvent::class).first()
        }
        assertEquals("Periodical backup is not available yet on desktop", event?.message)
    }
}
