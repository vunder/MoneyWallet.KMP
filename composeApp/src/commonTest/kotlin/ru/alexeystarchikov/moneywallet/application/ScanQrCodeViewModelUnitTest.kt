package ru.alexeystarchikov.moneywallet.application

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import kotlin.test.*

class ScanQrCodeViewModelUnitTest {
    private lateinit var appPrefsMock: ApplicationPreferenceAccessor
    private lateinit var sut: ScanQrCodeViewModel

    @BeforeTest
    fun setup() {
        appPrefsMock = mockk {
            every { showQrScanIconFlow } returns flowOf(false)
            every { languageFlow } returns flowOf("")
            every { isRussian } returns false
        }
        sut = ScanQrCodeViewModel(appPrefsMock)
    }

    @Test
    fun `isRussian should get value from preferences`() {
        sut.isRussian

        verify(exactly = 2) { appPrefsMock.isRussian }
    }

    @Test
    fun `showQrScanIcon should be isRussian by default (false)`() {
        every { appPrefsMock.isRussian } returns false

        assertFalse { sut.showQrScanIcon.value }
    }

    @Test
    fun `showQrScanIcon should be isRussian by default (true)`() {
        every { appPrefsMock.isRussian } returns true

        assertTrue { sut.showQrScanIcon.value }
    }
}