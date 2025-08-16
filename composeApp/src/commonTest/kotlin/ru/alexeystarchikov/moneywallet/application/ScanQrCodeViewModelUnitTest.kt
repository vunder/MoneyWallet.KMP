package ru.alexeystarchikov.moneywallet.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import kotlin.test.BeforeTest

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

//    @Test
//    fun `showQrScanIcon should be false when isRussian=false`() = runTest {
//        every { appPrefsMock.isRussian } returns false
//        every { platformMock.country } returns "Russia"
//        showQrScanIconFlowMock.emit(true)
//
//        assertFalse { sut.showQrScanIcon.first() }
//    }
//
//    @Test
//    fun `showQrScanIcon should be true when isRussian=true`() = runTest {
//        every { appPrefsMock.isRussian } returns true
//        every { platformMock.country } returns "Russia"
//        showQrScanIconFlowMock.emit(true)
//
//        assertTrue { sut.showQrScanIcon.first() }
//    }
}