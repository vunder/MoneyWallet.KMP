package ru.alexeystarchikov.moneywallet.measure

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class Event(
    val id: String,
    val type: String,

    // Typed events data
    @SerialName("exception")
    val exception: ExceptionData? = null,
    @SerialName("screen_view")
    val screenView: ScreenViewData? = null,
    @SerialName("custom")
    val custom: CustomEventData? = null,
    @SerialName("app_exit")
    val appExit: ApplicationExitData? = null,
    @SerialName("memory_usage")
    val memoryUsage: MemoryUsageData? = null,
    @SerialName("memory_usage_absolute")
    val memoryUsageAbsolute: MemoryUsageAbsoluteData? = null,
    @SerialName("cpu_usage")
    val cpuUsage: CpuUsageData? = null,
    @SerialName("lifecycle_app")
    val lifecycleApp: LifecycleAppData? = null,
    @SerialName("http")
    val http: HttpData? = null,

    @SerialName("session_id")
    val sessionId: String,
    val timestamp: String,

    @SerialName("user_triggered")
    val userTriggered: Boolean,

    //event type fields
    @SerialName("attribute")
    val attributes: EventAttribute? = null,

    @SerialName("user_defined_attribute")
    val userAttributes: Map<String, String>? = null,
)
