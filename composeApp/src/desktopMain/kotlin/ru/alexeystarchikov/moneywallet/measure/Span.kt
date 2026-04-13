package ru.alexeystarchikov.moneywallet.measure

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
internal data class Span(
    /**
     * The name of the span. Used to identify spans on the dashboard.
     */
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
    /**
     * One of:
     * - ok: 0
     * - error: 1
     * - unset: 2
     * Signifies operation success/failure.
     */
    val status: Int,

    @SerialName("attributes")
    val attributes: SpanAttribute? = null,

    @SerialName("user_defined_attribute")
    val userAttributes: JsonObject? = null,

    /**
     * Named time markers within a span. Example: lifecycle events like on_create, on_resume.
     */
    val checkpoints: List<Checkpoint> = emptyList()
)
