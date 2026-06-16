package ru.alexeystarchikov.moneywallet.preferences.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PreferencesViewModelUnitTest {
    private lateinit var appPreferenceAccessor: ApplicationPreferenceAccessor
    private lateinit var sut: PreferencesViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        appPreferenceAccessor = mock {
            every { extendedPreferencesFlow } returns flowOf(false)
            every { isRussian } returns false
        }

        sut = PreferencesViewModel(appPreferenceAccessor)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `extendedPreferences should return false by default`() {
        assertFalse(sut.extendedPreferences.value)
    }

    @Test
    fun `isRussian should reflect preference`() {
        assertFalse(sut.isRussian)
    }

}
