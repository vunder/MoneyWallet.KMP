package ru.alexeystarchikov.moneywallet.main_screen.application

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class StartupDialogsUnitTest {
    private val dispatcher = StandardTestDispatcher()
    private val sut = StartupDialogs()

    private val whatsNewOpen get() = sut.state.value.whatsNewOpen
    private fun visible(dialog: StartupDialog) = sut.state.value.isVisible(dialog)

    private fun test(body: suspend TestScope.() -> Unit) = runTest(dispatcher) { body() }

    @BeforeTest
    fun setup() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() {
        sut.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `What's new opens when nothing else is expected`() {
        sut.setWhatsNewReady(true)

        assertTrue(whatsNewOpen)
    }

    @Test
    fun `What's new waits until every startup check has finished`() = test {
        val first = CompletableDeferred<Boolean>()
        val second = CompletableDeferred<Boolean>()
        sut.check(StartupDialog.AnalyticsConsent, flow { emit(first.await()) })
        sut.check(StartupDialog.AppRate, flow { emit(second.await()) })
        sut.setWhatsNewReady(true)

        first.complete(false)
        runCurrent()
        assertFalse(whatsNewOpen)

        second.complete(false)
        runCurrent()
        assertTrue(whatsNewOpen)
    }

    @Test
    fun `a needed dialog opens first and What's new follows when it closes`() = test {
        sut.check(StartupDialog.AnalyticsConsent, flowOf(true))
        sut.setWhatsNewReady(true)
        runCurrent()
        assertTrue(visible(StartupDialog.AnalyticsConsent))
        assertFalse(whatsNewOpen)

        sut.setOpen(StartupDialog.AnalyticsConsent, false)

        assertFalse(visible(StartupDialog.AnalyticsConsent))
        assertTrue(whatsNewOpen)
    }

    @Test
    fun `What's new waits for the whole database update and not only its first step`() = test {
        val databaseOpened = CompletableDeferred<Boolean>()
        sut.check(StartupDialog.DatabaseUpdate, flow { emit(databaseOpened.await()) })
        sut.setWhatsNewReady(true)

        sut.setOpen(StartupDialog.DatabaseUpdate, true)
        sut.setOpen(StartupDialog.DatabaseUpdate, false)
        runCurrent()
        assertFalse(whatsNewOpen)

        databaseOpened.complete(false)
        runCurrent()
        assertTrue(whatsNewOpen)
    }

    @Test
    fun `a dialog needed later waits for What's new instead of hiding it`() {
        sut.setWhatsNewReady(true)

        sut.setOpen(StartupDialog.VersionUpdate, true)
        assertTrue(whatsNewOpen)
        assertFalse(visible(StartupDialog.VersionUpdate))

        sut.setWhatsNewReady(false)
        assertFalse(whatsNewOpen)
        assertTrue(visible(StartupDialog.VersionUpdate))
    }

    @Test
    fun `What's new gives way to the store's update dialog and returns when it closes`() {
        sut.setWhatsNewReady(true)

        sut.setOpen(StartupDialog.StoreUpdate, true)
        assertFalse(whatsNewOpen)

        sut.setOpen(StartupDialog.StoreUpdate, false)
        assertTrue(whatsNewOpen)
    }

    @Test
    fun `a slow check stops holding What's new back after its time limit`() = test {
        sut.check(StartupDialog.VersionUpdate, flow { awaitCancellation() }, timeout = 5.seconds)
        sut.setWhatsNewReady(true)

        advanceTimeBy(4.seconds)
        runCurrent()
        assertFalse(whatsNewOpen)

        advanceTimeBy(1.seconds)
        runCurrent()
        assertTrue(whatsNewOpen)
    }

    @Test
    fun `a result after the time limit still opens the dialog once What's new is closed`() = test {
        val answer = CompletableDeferred<Boolean>()
        sut.check(StartupDialog.VersionUpdate, flow { emit(answer.await()) }, timeout = 5.seconds)
        sut.setWhatsNewReady(true)
        advanceTimeBy(6.seconds)
        runCurrent()

        answer.complete(true)
        runCurrent()
        assertTrue(whatsNewOpen)

        sut.setWhatsNewReady(false)
        assertTrue(visible(StartupDialog.VersionUpdate))
    }

    @Test
    fun `a failed or empty check doesn't block What's new`() = test {
        sut.check(StartupDialog.VersionUpdate, flow { error("offline") })
        sut.check(StartupDialog.AppRate, flowOf())
        sut.setWhatsNewReady(true)
        runCurrent()

        assertTrue(whatsNewOpen)
    }

    @Test
    fun `a check keeps watching after its first answer`() = test {
        val needed = MutableSharedFlow<Boolean>()
        sut.check(StartupDialog.AppRate, needed)
        runCurrent()

        needed.emit(false)
        runCurrent()
        assertFalse(visible(StartupDialog.AppRate))

        needed.emit(true)
        runCurrent()
        assertTrue(visible(StartupDialog.AppRate))
    }

    @Test
    fun `a check runs once even when the screen is recreated`() = test {
        var runs = 0
        repeat(2) {
            sut.check(StartupDialog.AnalyticsConsent, flow { runs++; emit(false) })
            runCurrent()
        }

        assertEquals(1, runs)
    }
}
