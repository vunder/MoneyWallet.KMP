package ru.alexeystarchikov.moneywallet.whatsNew.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.application.ApplicationPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessorImplUnitTest
import ru.alexeystarchikov.moneywallet.whatsNew.data.ReleaseNotesReader
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class WhatsNewServiceUnitTest : PreferenceAccessorImplUnitTest() {
    private val platformMock: Platform = mock(MockMode.autofill) { every { language } returns "en" }
    private lateinit var preferences: ApplicationPreferenceAccessorImpl

    @BeforeTest
    fun setup() {
        setupBase()
        preferences = ApplicationPreferenceAccessorImpl(dataStoreFactoryMock, platformMock, mock())
    }

    private fun service(current: String, hasTransactions: Boolean = true) = WhatsNewService(
        preferences = preferences,
        reader = ReleaseNotesReader(
            platformMock,
            listOf("3.9", "3.10", "3.11", "3.12").associateWith { mapOf("en" to "Notes $it") }
        ),
        currentVersion = current,
        hasTransactions = { hasTransactions }
    )

    private suspend fun WhatsNewService.pendingVersions() = pending().map { it.version }

    @Test
    fun `update shows all missed versions with the newest first`() = runTest {
        preferences.setWhatsNewSeenVersion("3.9")

        assertEquals(listOf("3.12", "3.11", "3.10"), service("3.12").pendingVersions())
    }

    @Test
    fun `versions newer than the installed one are not shown`() = runTest {
        preferences.setWhatsNewSeenVersion("3.9")

        assertEquals(listOf("3.10"), service("3.10").pendingVersions())
    }

    @Test
    fun `nothing is shown again after the notes were seen`() = runTest {
        preferences.setWhatsNewSeenVersion("3.11")
        service("3.12").markSeen()

        assertEquals(emptyList(), service("3.12").pendingVersions())
    }

    @Test
    fun `notes stay pending until they are marked as seen`() = runTest {
        preferences.setWhatsNewSeenVersion("3.11")
        service("3.12").pending()

        assertEquals(listOf("3.12"), service("3.12").pendingVersions())
    }

    @Test
    fun `downgrade shows nothing and keeps the seen version`() = runTest {
        preferences.setWhatsNewSeenVersion("3.12")

        assertEquals(emptyList(), service("3.10").pendingVersions())
        assertEquals("3.12", preferences.whatsNewSeenVersionFlow.first())
    }

    @Test
    fun `existing user without a seen version gets only the current version`() = runTest {
        assertEquals(listOf("3.12"), service("3.12", hasTransactions = true).pendingVersions())
    }

    @Test
    fun `fresh install shows nothing even after transactions are added`() = runTest {
        assertEquals(emptyList(), service("3.12", hasTransactions = false).pendingVersions())
        assertEquals(emptyList(), service("3.12", hasTransactions = true).pendingVersions())
    }

    @Test
    fun `current version without notes shows nothing and keeps missed versions for later`() = runTest {
        preferences.setWhatsNewSeenVersion("3.11")

        assertEquals(emptyList(), service("3.13").pendingVersions())
        assertEquals("3.11", preferences.whatsNewSeenVersionFlow.first())
    }

    @Test
    fun `history has all versions up to the installed one`() {
        assertEquals(listOf("3.11", "3.10", "3.9"), service("3.11").history().map { it.version })
    }
}
