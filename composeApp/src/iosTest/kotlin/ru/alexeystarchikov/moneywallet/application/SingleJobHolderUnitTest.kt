package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SingleJobHolderUnitTest {
    @Test
    fun cancelStopsRunningJob() = runTest {
        val holder = SingleJobHolder()
        val started = CompletableDeferred<Unit>()
        val job = holder.launch(CoroutineScope(Dispatchers.Default)) {
            started.complete(Unit)
            awaitCancellation()
        }
        started.await()

        holder.cancel()
        job.join()

        assertTrue(job.isCancelled)
    }

    @Test
    fun cancelWithoutJobDoesNothing() {
        SingleJobHolder().cancel()
    }

    @Test
    fun cancelDoesNotTouchFinishedJob() = runTest {
        val holder = SingleJobHolder()
        val job = holder.launch(CoroutineScope(Dispatchers.Default)) { }
        job.join()

        holder.cancel()

        assertFalse(job.isCancelled)
    }

    @Test
    fun cancelStopsEveryLaunchedJob() = runTest {
        val holder = SingleJobHolder()
        val scope = CoroutineScope(Dispatchers.Default)
        val first = holder.launch(scope) { awaitCancellation() }
        val second = holder.launch(scope) { awaitCancellation() }

        holder.cancel()
        first.join(); second.join()

        assertTrue(first.isCancelled)
        assertTrue(second.isCancelled)
    }

    @Test
    fun jobLaunchedAfterCancelStillRuns() = runTest {
        val holder = SingleJobHolder()
        holder.cancel()
        val ran = CompletableDeferred<Unit>()

        val job = holder.launch(CoroutineScope(Dispatchers.Default)) { ran.complete(Unit) }
        job.join()

        assertTrue(ran.isCompleted)
        assertFalse(job.isCancelled)
    }

    @Test
    fun cancellingScopeCancelsLaunchedJob() = runTest {
        val holder = SingleJobHolder()
        val scope = CoroutineScope(Job() + Dispatchers.Default)
        val job = holder.launch(scope) { awaitCancellation() }

        scope.cancel()
        job.join()

        assertTrue(job.isCancelled)
    }

    @Test
    fun cancelLeavesScopeAndSiblingsActive() = runTest {
        val holder = SingleJobHolder()
        val scope = CoroutineScope(Job() + Dispatchers.Default)
        val sibling = scope.launch { awaitCancellation() }
        val held = holder.launch(scope) { awaitCancellation() }

        holder.cancel()
        held.join()

        assertTrue(held.isCancelled)
        assertTrue(scope.isActive)
        assertTrue(sibling.isActive)
        scope.cancel()
    }

    @Test
    fun cancelSkipsJobsThatAlreadyFinished() = runTest {
        val holder = SingleJobHolder()
        val scope = CoroutineScope(Dispatchers.Default)
        val finished = holder.launch(scope) { }
        finished.join()
        val running = holder.launch(scope) { awaitCancellation() }

        holder.cancel()
        running.join()

        assertFalse(finished.isCancelled)
        assertTrue(running.isCancelled)
    }
}
