package ru.alexeystarchikov.moneywallet.synchronization

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

class RunningSyncsTest {
    private val sut = RunningSyncs()

    @Test
    fun `sync which is not stopped returns its result`() = runTest {
        assertEquals("done", sut.track { "done" })
    }

    @Test
    fun `failure of a sync reaches its caller`() = runTest {
        assertFailsWith<IllegalArgumentException> { sut.track { throw IllegalArgumentException() } }
    }

    @Test
    fun `stop waits until the sync has cleaned up`() = runTest {
        var isCleanedUp = false
        val result = async {
            sut.track<String> {
                try {
                    awaitCancellation()
                } finally {
                    withContext(NonCancellable) { delay(1.seconds) }
                    isCleanedUp = true
                }
            }
        }
        runCurrent()

        sut.stop()

        assertTrue(isCleanedUp)
        assertNull(result.await())
    }

    @Test
    fun `stop fails when the sync does not end`() = runTest {
        val sync = launch { sut.track { withContext(NonCancellable) { delay(1.hours) } } }
        runCurrent()

        assertFailsWith<IllegalStateException> { sut.stop() }

        sync.join()
    }

    @Test
    fun `stop does nothing without a running sync`() = runTest {
        sut.track { "done" }

        sut.stop()
    }
}
