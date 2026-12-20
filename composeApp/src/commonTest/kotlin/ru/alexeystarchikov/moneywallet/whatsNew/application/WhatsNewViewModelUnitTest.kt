package ru.alexeystarchikov.moneywallet.whatsNew.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.application.ApplicationPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessorImplUnitTest
import ru.alexeystarchikov.moneywallet.whatsNew.data.ReleaseNotesReader
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class WhatsNewViewModelUnitTest : PreferenceAccessorImplUnitTest() {
    private val platformMock: Platform = mock(MockMode.autofill) { every { language } returns "en" }
    private lateinit var preferences: ApplicationPreferenceAccessorImpl

    @BeforeTest
    fun setup() {
        setupBase()
        preferences = ApplicationPreferenceAccessorImpl(dataStoreFactoryMock, platformMock, mock())
    }

    private fun viewModel() = WhatsNewViewModel(
        WhatsNewService(
            preferences = preferences,
            reader = ReleaseNotesReader(platformMock, mapOf("3.12" to mapOf("en" to "Notes"))),
            currentVersion = "3.12",
            hasTransactions = { true }
        )
    )

    @Test
    fun `load shows pending notes without marking them as seen`() = runTest {
        preferences.setWhatsNewSeenVersion("3.11")
        val sut = viewModel()

        sut.load()
        advanceUntilIdle()

        assertEquals(listOf("3.12"), sut.pending.value.map { it.version })
        assertEquals("3.11", preferences.whatsNewSeenVersionFlow.first())
    }

    @Test
    fun `dismiss hides the notes and they are not shown on the next launch`() = runTest {
        preferences.setWhatsNewSeenVersion("3.11")
        val sut = viewModel()
        sut.load()
        advanceUntilIdle()

        sut.dismiss()
        advanceUntilIdle()
        val nextLaunch = viewModel()
        nextLaunch.load()
        advanceUntilIdle()

        assertEquals(emptyList(), sut.pending.value)
        assertEquals(emptyList(), nextLaunch.pending.value)
        assertEquals("3.12", preferences.whatsNewSeenVersionFlow.first())
    }
}
