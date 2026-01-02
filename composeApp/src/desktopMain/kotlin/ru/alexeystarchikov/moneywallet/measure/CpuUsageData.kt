package ru.alexeystarchikov.moneywallet.measure

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CpuUsageData(
    @SerialName("num_cores")
    val numCores: Int,
    @SerialName("clock_speed")
    val clockSpeed: Long,
    @SerialName("uptime")
    val uptime: Long,
    @SerialName("utime")
    val utime: Long,
    @SerialName("stime")
    val stime: Long,
    @SerialName("cutime")
    val cutime: Long,
    @SerialName("cstime")
    val cstime: Long,
    @SerialName("interval")
    val interval: Long,
    @SerialName("percentage_usage")
    val percentageUsage: Double,
    @SerialName("start_time")
    val startTime: Long
)
