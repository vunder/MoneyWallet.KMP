package ru.alexeystarchikov.moneywallet.synchronization

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/** Knows the synchronizations which run now, so that they can be stopped. */
class RunningSyncs {
    private val jobs = MutableStateFlow(emptySet<Job>())

    /** Runs [sync]; returns null if it was cancelled by [stop]. */
    suspend fun <T : Any> track(sync: suspend () -> T): T? = coroutineScope {
        val job = async(start = CoroutineStart.LAZY) { sync() }
        jobs.update { it + job }
        try {
            job.await()
        } catch (_: CancellationException) {
            currentCoroutineContext().ensureActive()
            null
        } finally {
            jobs.update { it - job }
        }
    }

    /** Cancels everything that runs and waits for its end. Throws if it does not end in time. */
    suspend fun stop() {
        val running = jobs.value
        running.forEach { it.cancel() }
        withTimeoutOrNull(STOP_TIMEOUT) { running.joinAll() }
            ?: error("Synchronization is still running")
    }

    companion object {
        /** Workers are created in many places, also outside of DI */
        val shared = RunningSyncs()

        private val STOP_TIMEOUT = 15.seconds
    }
}
