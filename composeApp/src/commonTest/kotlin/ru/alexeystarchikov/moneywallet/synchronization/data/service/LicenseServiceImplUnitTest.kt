package ru.alexeystarchikov.moneywallet.synchronization.data.service

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import dev.jordond.connectivity.Connectivity
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessorImplUnitTest
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

class LicenseServiceImplUnitTest : PreferenceAccessorImplUnitTest() {

    @Test
    fun `init should not disable sync when license is invalid for a long time`() = runTest {
        val now = Clock.System.now()
        val syncPrefsMock = mock<SynchronizationPreferenceAccessor> {
            every { syncEnabledFlow } returns flowOf(true)
            everySuspend { setSyncEnabled(any()) } returns Unit
        }
        val connectivityMock = mock<Connectivity> {
            everySuspend { status() } returns Connectivity.Status.Connected(false)
        }
        val timeServiceMock = mock<TimeService> {
            every { getLocalDate() } returns LocalDate(2026, 10, 18)
            every { getLocalDateTime() } returns LocalDateTime(2026, 10, 18, 12, 0)
            every { getTime() } returns now.toEpochMilliseconds()
        }
        val sut = LicenseServiceImpl(
            mock(), mock(), syncPrefsMock, dataStoreFactoryMock,
            timeServiceMock, connectivityMock, mock(), mock()
        )
        // No saved license, last positive check 20 days ago, checked yesterday (no server re-check)
        dataStoreMock.edit {
            it[longPreferencesKey(LicenseServiceImpl.LICENSE_LAST_POSITIVE_CHECK)] =
                (now - 20.days).toEpochMilliseconds()
            it[longPreferencesKey(LicenseServiceImpl.LICENSE_LAST_CHECK)] =
                (now - 1.days).toEpochMilliseconds()
        }

        sut.init()

        verifySuspend(VerifyMode.not) { syncPrefsMock.setSyncEnabled(any()) }
    }
}
