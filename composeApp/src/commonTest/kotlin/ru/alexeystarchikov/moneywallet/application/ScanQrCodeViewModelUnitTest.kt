package ru.alexeystarchikov.moneywallet.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScanQrCodeViewModelUnitTest {
    private lateinit var appPrefsMock: ApplicationPreferenceAccessor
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
        sut = ScanQrCodeViewModel(appPrefsMock)
    }

    @Test
    fun `isRussian should get value from preferences`() {
        sut.isRussian

        verify(VerifyMode.exactly(2)) { appPrefsMock.isRussian }
    }

    @Test
    fun `showQrScanIcon should be isRussian by default (false)`() = runTest {
        every { appPrefsMock.isRussian } returns false
        showQrScanIconFlowMock.emit(true)

        assertFalse { sut.showQrScanIcon.first() }
    }

    @Test
    fun `showQrScanIcon should be isRussian by default (true)`() = runTest {
        every { appPrefsMock.isRussian } returns true
        showQrScanIconFlowMock.emit(true)

        assertTrue { sut.showQrScanIcon.drop(1).first() }
    }
}