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
    @SerialName("thread_name")
    val threadName: String,
) {
    @SerialName("platform")
    val platform: String = "android"

    @SerialName("measure_sdk_version")
    val measureSdkVersion: String = "0.24.1"

    @SerialName("os_name")
    val osName: String = "android"

    @SerialName("os_version")
    val osVersion: String = "0"

    @SerialName("network_type")
    val networkType: String = "unknown"

    @SerialName("network_provider")
    val networkProvider: String = "unknown"

    @SerialName("network_generation")
    val networkGeneration: String = "unknown"

    @SerialName("device_cpu_arch")
    val deviceCpuArch: String? = null

    @SerialName("device_name")
    val deviceName: String = "unknown"

    @SerialName("device_model")
    val deviceModel: String = "unknown"

    @SerialName("device_manufacturer")
    val deviceManufacturer: String = "unknown"

    @SerialName("device_locale")
    val deviceLocale: String = java.util.Locale.getDefault().toLanguageTag()
}
