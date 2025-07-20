package ru.alexeystarchikov.moneywallet.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScanQrCodeViewModelUnitTest {
    private lateinit var appPrefsMock: ApplicationPreferenceAccessor
    private lateinit var platformMock: Platform
    private lateinit var showQrScanIconFlowMock: MutableStateFlow<Boolean>
    private lateinit var sut: ScanQrCodeViewModel

    @BeforeTest
    fun setup() {
        showQrScanIconFlowMock = MutableStateFlow(false)
        appPrefsMock = mock {
            every { showQrScanIconFlow } returns showQrScanIconFlowMock
            every { languageFlow } returns flowOf("")
            every { isRussian } returns false
        }
        platformMock = mock {
            every { isDebug } returns false
        }
        sut = ScanQrCodeViewModel(appPrefsMock, platformMock)
    }

    @Test
    fun `showQrScanIcon should be false when isRussian=false`() = runTest {
        every { appPrefsMock.isRussian } returns false
        every { platformMock.country } returns "Russia"
        showQrScanIconFlowMock.emit(true)

        assertFalse { sut.showQrScanIcon.first() }
    }

    @Test
    fun `showQrScanIcon should be true when isRussian=true`() = runTest {
        every { appPrefsMock.isRussian } returns true
        every { platformMock.country } returns "Russia"
        showQrScanIconFlowMock.emit(true)

        assertTrue { sut.showQrScanIcon.first() }
    }

    @Test
    fun `showQrScanIcon should be false with non-Russia country`() = runTest {
        every { appPrefsMock.isRussian } returns true
        every { platformMock.country } returns "foo"
        showQrScanIconFlowMock.emit(true)

        assertFalse { sut.showQrScanIcon.first() }
    }
}