package ru.alexeystarchikov.moneywallet.measure

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EventAttribute(
    @SerialName("installation_id")
    val installationId: String,
    @SerialName("app_version")
    val appVersion: String,
    @SerialName("app_build")
    val appBuild: String,
    @SerialName("app_unique_id")
    val appId: String,
    val platform: String,
    @SerialName("thread_name")
    val threadName: String,
    @SerialName("measure_sdk_version")
    val measureSdkVersion: String,
    @SerialName("os_name")
    val osName: String,
    @SerialName("os_version")
    val osVersion: String,
    @SerialName("network_type")
    val networkType: String = "unknown",
    @SerialName("network_provider")
    val networkProvider: String = "unknown",
    @SerialName("network_generation")
    val networkGeneration: String = "unknown",
    @SerialName("device_cpu_arch")
    val deviceCpuArch: String,
    @SerialName("device_locale")
    val deviceLocale: String? = null
)
