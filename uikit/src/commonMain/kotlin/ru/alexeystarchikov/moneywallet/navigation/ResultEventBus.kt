package ru.alexeystarchikov.moneywallet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Passes a result from a destination to whichever destination consumes it, without knowing
 * which one opened it (the Nav3 "results as events" pattern).
 *
 * A result is kept until it is collected, and is delivered once. Sending again before it is
 * collected replaces the pending result. Use from the main thread only.
 */
class ResultEventBus {
    private val channels = mutableMapOf<String, Channel<Any?>>()

    private fun channel(key: String) = channels.getOrPut(key) { Channel(Channel.CONFLATED) }

    fun <T> sendResult(key: String, result: T) {
        channel(key).trySend(result)
    }

    /** Drops a pending result for [key]; active collectors keep collecting. */
    fun removeResult(key: String) {
        val channel = channels[key] ?: return
        while (channel.tryReceive().isSuccess) {
            // drain
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun <T> results(key: String): Flow<T> = channel(key).receiveAsFlow() as Flow<T>
}

/** Result keys shared between modules. */
object ResultKeys {
    /** `Boolean`: whether the transaction editor saved changes; sent to the destination that opened it. */
    const val TRANSACTION_CHANGED = "transaction-edit.changed"
}

val LocalResultEventBus = staticCompositionLocalOf<ResultEventBus> {
    error("No ResultEventBus provided")
}

/** Calls [onResult] for every result sent to [key] while this composable is in the composition. */
@Composable
fun <T> ResultEffect(
    key: String,
    bus: ResultEventBus = LocalResultEventBus.current,
    onResult: suspend (T) -> Unit
) {
    val currentOnResult by rememberUpdatedState(onResult)
    LaunchedEffect(bus, key) {
        bus.results<T>(key).collect { currentOnResult(it) }
    }
}
