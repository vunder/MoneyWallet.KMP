package ru.alexeystarchikov.moneywallet.navigation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ResultEventBusTest {
    private val bus = ResultEventBus()

    // Collects everything delivered to [key] while [block] runs
    private fun kotlinx.coroutines.test.TestScope.received(
        key: String,
        block: () -> Unit
    ): List<Boolean> {
        val values = mutableListOf<Boolean>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            bus.results<Boolean>(key).toList(values)
        }
        block()
        advanceUntilIdle()
        job.cancel()
        return values
    }

    @Test
    fun `result sent before collecting is delivered`() = runTest {
        bus.sendResult("changed", true)

        assertEquals(true, bus.results<Boolean>("changed").first())
    }

    @Test
    fun `result sent while collecting is delivered`() = runTest {
        assertEquals(listOf(true), received("changed") { bus.sendResult("changed", true) })
    }

    @Test
    fun `result is consumed once`() = runTest {
        bus.sendResult("changed", true)
        bus.results<Boolean>("changed").first()

        assertTrue(received("changed") {}.isEmpty())
    }

    @Test
    fun `latest pending result wins`() = runTest {
        bus.sendResult("changed", true)
        bus.sendResult("changed", false)

        assertEquals(listOf(false), received("changed") {})
    }

    @Test
    fun `removed result is not delivered`() = runTest {
        bus.sendResult("changed", true)
        bus.removeResult("changed")

        assertTrue(received("changed") {}.isEmpty())
    }

    @Test
    fun `removing a result keeps an active collector working`() = runTest {
        val values = received("changed") {
            bus.removeResult("changed")
            bus.sendResult("changed", true)
        }

        assertEquals(listOf(true), values)
    }

    @Test
    fun `keys are independent`() = runTest {
        bus.sendResult("a", true)

        assertTrue(received("b") {}.isEmpty())
        assertEquals(true, bus.results<Boolean>("a").first())
    }
}
