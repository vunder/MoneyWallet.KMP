package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch

// Keeps the jobs it launched so they can be cancelled from elsewhere (e.g. a notification action)
class SingleJobHolder {
    private val parent = SupervisorJob()

    fun launch(scope: CoroutineScope, block: suspend CoroutineScope.() -> Unit): Job =
        scope.launch(parent, block = block)

    fun cancel() = parent.cancelChildren()
}
