package ru.alexeystarchikov.moneywallet.main_screen.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppRateImplUnitTest {
    private lateinit var storageMock: AppRateStorage
    private lateinit var timeServiceMock: TimeService

    private lateinit var sut: AppRateImpl

    @BeforeTest
    fun setup() {
        storageMock = mock(MockMode.autofill)
        timeServiceMock = mock {
            every { getTime() } returns 0L
        }

        sut = AppRateImpl(storageMock, timeServiceMock)
    }

    @Test
    fun `monitor should call isFirstLaunch and increaseLaunchTimes`() = runTest {
        sut.monitor()

        verifySuspend {
            storageMock.isFirstLaunch()
            storageMock.increaseLaunchTimes()
        }
    }

    @Test
    fun `monitor should should not call storage's setInstallDate when isFirstLaunch is false`() =
        runTest {
            everySuspend { storageMock.isFirstLaunch() } returns false

            sut.monitor()

            verifySuspend(VerifyMode.exactly(0)) { storageMock.setInstallDate() }
        }

    @Test
    fun `monitor should should call storage's setInstallDate when isFirstLaunch is true`() =
        runTest {
            everySuspend { storageMock.isFirstLaunch() } returns true

            sut.monitor()

            verifySuspend { storageMock.setInstallDate() }
        }

    @Test
    fun `shouldShowRateDialog should be true`() = runTest {
        everySuspend { storageMock.getIsAgreeShowDialog() } returns true
        everySuspend { storageMock.getLaunchTimes() } returns 11
        val dayMilliseconds = 24 * 60 * 60 * 1000
        everySuspend { storageMock.getInstallDate() } returns -3L * dayMilliseconds
        everySuspend { storageMock.getRemindInterval() } returns -2L * dayMilliseconds
        everySuspend { timeServiceMock.getTime() } returns 1

        assertTrue(sut.shouldShowRateDialog())
    }

    @Test
    fun `shouldShowRateDialog should be false when launches less that 10`() = runTest {
        everySuspend { storageMock.getLaunchTimes() } returns 7

        everySuspend { storageMock.getIsAgreeShowDialog() } returns true
        val dayMilliseconds = 24 * 60 * 60 * 1000
        everySuspend { storageMock.getInstallDate() } returns -3L * dayMilliseconds
        everySuspend { storageMock.getRemindInterval() } returns -2L * dayMilliseconds
        everySuspend { timeServiceMock.getTime() } returns 1

        assertFalse(sut.shouldShowRateDialog())
    }

    @Test
    fun `shouldShowRateDialog should be false when installDate is more than 3 days in the past`() =
        runTest {
            val dayMilliseconds = 24 * 60 * 60 * 1000
            everySuspend { storageMock.getInstallDate() } returns -1L * dayMilliseconds

            everySuspend { storageMock.getIsAgreeShowDialog() } returns true
            everySuspend { storageMock.getLaunchTimes() } returns 11
            everySuspend { storageMock.getRemindInterval() } returns -2L * dayMilliseconds
            everySuspend { timeServiceMock.getTime() } returns 1

            assertFalse(sut.shouldShowRateDialog())
        }

    @Test
    fun `shouldShowRateDialog should be false when remindInterval is more that 2 days in the past`() =
        runTest {
            val dayMilliseconds = 24 * 60 * 60 * 1000
            everySuspend { storageMock.getRemindInterval() } returns -1L * dayMilliseconds

            everySuspend { storageMock.getIsAgreeShowDialog() } returns true
            everySuspend { storageMock.getLaunchTimes() } returns 11
            everySuspend { storageMock.getInstallDate() } returns -3L * dayMilliseconds
            everySuspend { timeServiceMock.getTime() } returns 1

            assertFalse(sut.shouldShowRateDialog())
        }
}