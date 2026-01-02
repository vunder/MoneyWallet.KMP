package ru.alexeystarchikov.moneywallet.measure

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MemoryUsageData(
    @SerialName("java_max_heap")
    val javaMaxHeap: Long,
    @SerialName("java_total_heap")
    val javaTotalHeap: Long,
    @SerialName("java_free_heap")
    val javaFreeHeap: Long,
    @SerialName("total_pss")
    val totalPss: Long,
    @SerialName("rss")
    val rss: Long,
    @SerialName("native_total_heap")
    val nativeTotalHeap: Long,
    @SerialName("native_free_heap")
    val nativeFreeHeap: Long,
    @SerialName("interval")
    val interval: Long
)
