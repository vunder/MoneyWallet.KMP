package ru.alexeystarchikov.moneywallet.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ApplicationThemeDetector
import ru.alexeystarchikov.moneywallet.models.Theme
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class ApplicationAppearanceViewModelUnitTest {
    private lateinit var themeDetectorMock: ApplicationThemeDetector
    private val themePrefsFlow = MutableSharedFlow<Theme>(1)
    private val isDarkFlow = MutableSharedFlow<Boolean?>(1)
    private lateinit var appPrefsMock: ApplicationPreferenceAccessor

    private lateinit var sut: ApplicationAppearanceViewModel

    @BeforeTest
    fun setup() {
        themeDetectorMock = mock {
            every { isDark } returns isDarkFlow
        }
        appPrefsMock = mock {
            every { themeFlow } returns themePrefsFlow
        }
        sut = ApplicationAppearanceViewModel(themeDetectorMock, appPrefsMock)
    }

    @AfterTest
    fun tearDown() {
        themePrefsFlow.resetReplayCache()
        isDarkFlow.resetReplayCache()
    }

    @Test
    fun `isDark should be null by default`() = runTest {
        assertNull(sut.isDark.first())
    }

    @Test
    fun `isDark should not use ThemeDetector when settings set to Light`() = runTest {
        themePrefsFlow.emit(Theme.Light)

        sut.isDark.first()

        verify(VerifyMode.not) {
            themeDetectorMock.isDark
        }
    }

    @Test
    fun `isDark should not use ThemeDetector when settings set to Dark`() = runTest {
        themePrefsFlow.emit(Theme.Dark)

        sut.isDark.first()

        verify(VerifyMode.not) {
            themeDetectorMock.isDark
        }
    }

    @Test
    fun `isDark should use ThemeDetector when settings set to System`() = runTest {
        themePrefsFlow.emit(Theme.System)

        sut.isDark.first()

        verify {
            themeDetectorMock.isDark
        }
    }

    @Test
    @Ignore
    fun `isDark should be false when settings set to System and detector is not dark`() = runTest {
        themePrefsFlow.emit(Theme.System)
        isDarkFlow.emit(false)

        assertEquals(false, sut.isDark.drop(1).first())
    }

    @Test
    fun `isDark should be true when settings set to System and detector is dark`() = runTest {
        themePrefsFlow.emit(Theme.System)
        isDarkFlow.emit(true)

        assertEquals(true, sut.isDark.drop(1).first())
    }

    @Test
    fun `isDark should be null when settings set to System and detector is null`() = runTest {
        themePrefsFlow.emit(Theme.System)
        isDarkFlow.emit(null)

        assertNull(sut.isDark.first())
    }
}
