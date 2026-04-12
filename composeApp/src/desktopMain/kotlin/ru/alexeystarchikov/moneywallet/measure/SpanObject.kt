package ru.alexeystarchikov.moneywallet.measure

import ru.alexeystarchikov.moneywallet.domain.TraceSpan
import kotlin.random.Random
import kotlin.time.Clock

@OptIn(ExperimentalStdlibApi::class)
internal class SpanObject(
    val name: String,
    parent: String? = null
) : TraceSpan {
    val traceId: String = parent ?: Random.nextBytes(16).toHexString()

    val id: String = Random.nextBytes(8).toHexString()
    private var result: Boolean? = null
    fun getStatus(): Int =
        when (result) {
            true -> 1
            false -> 2
            else -> 0
        }

    private val children = ArrayList<SpanObject>()
    fun getChildren(): List<SpanObject> = children
    private val checkpoints = ArrayList<Pair<String, Long>>()
    fun getCheckpoints(): List<Pair<String, Long>> = checkpoints
    val startTime = Clock.System.now().toEpochMilliseconds()
    private var stopTime: Long = 0
    fun getDuration(): Long = stopTime - startTime

    fun getStopTime() = stopTime

    override fun checkpoint(name: String) {
        checkpoints.add(name to Clock.System.now().toEpochMilliseconds())
    }

    override fun end(ok: Boolean) =
        doEnd(ok)

    override fun startNew(name: String): TraceSpan {
        val child = SpanObject(name, traceId)
        children.add(child)
        return child
    }

    override fun close() {
        children.forEach { it.close() }
        doEnd(null)
    }

    private fun doEnd(ok: Boolean?) {
        if (stopTime == 0L) {
            result = ok
            children.forEach { it.doEnd(ok) }
            stopTime = Clock.System.now().toEpochMilliseconds()
        }
    }

    fun hasEnded(): Boolean =
        stopTime != 0L

//    private fun appendSpans(list: ArrayList<Span>, trace: String? = null) {
//        val traceId = trace ?: run {
//            val traceBytes = Random.nextBytes(16)
//            traceBytes.toHexString()
//        }
//        list.add(Span(
//            name = this.name,
//            traceId = traceId,
//            spanId = id,
//            parentId = null,
//            sessionId = ""
//        ))
//    }
}
