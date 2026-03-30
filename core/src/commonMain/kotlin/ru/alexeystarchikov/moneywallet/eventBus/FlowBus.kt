package me.kosert.flowbus

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Log
import kotlin.reflect.KClass

/**
 * This class holds all state flows and handles event posting.
 * You can use [GlobalBus] that is just plain instance of this class or create your own implementation.
 */
@OptIn(ExperimentalCoroutinesApi::class)
open class FlowBus {

    private val flows = mutableMapOf<KClass<*>, MutableSharedFlow<*>>()

    /**
     * Gets a MutableSharedFlow for events of the given type. Creates new if one doesn't exist.
     * @return MutableSharedFlow for events that are instances of clazz
     */
    @Suppress("UNCHECKED_CAST")
    internal fun <T : Any> forEvent(clazz: KClass<T>, replay: Int = 10): MutableSharedFlow<T?> {
        return flows.getOrPut(clazz) { MutableSharedFlow<T?>(replay = replay) } as MutableSharedFlow<T?>
    }

    /**
     * Gets a Flow for events of the given type.
     *
     * **This flow never completes.**
     *
     * The returned Flow is _hot_ as it is based on a [kotlinx.coroutines.flow.SharedFlow]. This means a call to [kotlinx.coroutines.flow.collect] never completes normally, calling [kotlinx.coroutines.flow.toList] will suspend forever, etc.
     *
     * You are entirely responsible to cancel this flow. To cancel this flow, the scope in which the coroutine is running needs to be cancelled.
     * @see [kotlinx.coroutines.flow.SharedFlow]
     */
    fun <T : Any> getFlow(clazz: KClass<T>): Flow<T> {
        return forEvent(clazz).asSharedFlow().filterNotNull()
    }

    /**
     * Posts new event to SharedFlow of the [event] type.
     * @param retain If the [event] should be retained in the flow for future subscribers. This is true by default.
     */
    fun <T : Any> post(event: T, retain: Boolean = true) {
        val flow = forEvent(event::class as KClass<T>)
        flow.tryEmit(event).also {
            if (!it) {
                Log.d("", "Cannot push item, pushing it in coroutine")
                CoroutineScope(Job() + Dispatchers.Unconfined).launch {
                    flow.emit(event)
                }
//                throw IllegalStateException("SharedFlow cannot take element, this should never happen")
            }
        }
        if (!retain) {
            // without starting a coroutine here, the event is dropped immediately
            // and not delivered to subscribers
            CoroutineScope(Job() + Dispatchers.Unconfined).launch {
                dropEvent(event::class)
            }
        }
    }

    /**
     * Returns last posted event that was instance of [clazz] or `null` if no event of the given type is retained.
     * @return Retained event that is instance of [clazz]
     */
//    fun <T : Any> getLastEvent(clazz: Class<T>): T? {
//        return flows.getOrElse(clazz) { null }?.value as T?
//    }

    /**
     *  Removes retained event of type [clazz]
     */
//    fun <T> dropEvent(clazz: KClass<T>) {
//        if (!flows.contains(clazz)) return
//        val channel = flows[clazz] as MutableSharedFlow<T?>
////        channel.tryEmit(null)
//        channel.resetReplayCache()
//    }

    fun dropEvent(clazz: KClass<*>) {
        if (!flows.contains(clazz)) return
        val channel = flows[clazz] as MutableSharedFlow<*>
//        channel.tryEmit(null)
        channel.resetReplayCache()
    }

    /**
     *  Removes all retained events
     */
    @Suppress("UNCHECKED_CAST")
    fun dropAll() {
        flows.values.forEach {
            (it as MutableSharedFlow<Any?>).tryEmit(null)
        }
    }
}
