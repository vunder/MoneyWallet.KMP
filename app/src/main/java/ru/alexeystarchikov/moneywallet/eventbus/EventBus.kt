package ru.alexeystarchikov.moneywallet.eventbus

import io.reactivex.rxjava3.core.Observable

interface EventBus {
    fun <E : BusEvent> publish(queue: Queue<E>, e: E)

    fun <E : BusEvent> queue(queue: Queue<E>): EventSubject<E>

    fun <E : BusEvent> consumeReplayQueue(queue: Queue<E>): Observable<E>

    fun <E : BusEvent> clearReplayQueue(queue: Queue<E>)

    fun <E : BusEvent> consumeReplayQueue(
        queue: Queue<E>,
        actionBeforeClearingQueue: (t: E) -> Boolean
    ): Observable<E>

    suspend fun <E : BusEvent> publish(event: E)
    suspend fun <E : BusEvent> subscribe(onEvent: (E) -> Unit)
}
