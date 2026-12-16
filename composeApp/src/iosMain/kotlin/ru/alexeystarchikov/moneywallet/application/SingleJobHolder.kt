package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.concurrent.AtomicReference

// Keeps the jobs it launched so they can be cancelled from elsewhere (e.g. a notification action).
// Jobs stay children of the caller's scope; the holder only tracks them.
class SingleJobHolder {
    private val jobs = AtomicReference<Set<Job>>(emptySet())

    fun launch(scope: CoroutineScope, block: suspend CoroutineScope.() -> Unit): Job {
        val job = scope.launch(block = block)
        update { it + job }
        job.invokeOnCompletion { update { set -> set - job } }
        return job
    }

    fun cancel() = jobs.value.forEach { it.cancel() }

    private inline fun update(transform: (Set<Job>) -> Set<Job>) {
        while (true) {
            val current = jobs.value
            if (jobs.compareAndSet(current, transform(current))) return
        }
    }
}
