package ru.alexeystarchikov.moneywallet.measure

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class Span(
    val name: String,
    @SerialName("trace_id")
    val traceId: String,
    @SerialName("span_id")
    val spanId: String,
    @SerialName("parent_id")
    val parentId: String?,
    @SerialName("session_id")
    val sessionId: String,
    @SerialName("start_time")
    val startTime: String,
    @SerialName("end_time")
    val endTime: String,
    val duration: Long,
    val status: Int,

    //event type fields
    @SerialName("attribute")
    val attributes: EventAttribute? = null,

    val checkpoints: List<Checkpoint> = emptyList()
)
