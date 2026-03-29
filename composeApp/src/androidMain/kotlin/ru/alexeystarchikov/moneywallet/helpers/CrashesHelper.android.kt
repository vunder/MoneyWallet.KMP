package ru.alexeystarchikov.moneywallet.helpers

import android.os.Build
import android.util.Log
import io.ktor.client.statement.HttpResponse
import ru.alexeystarchikov.moneywallet.AndroidCrashLogger

actual object CrashesHelper {
    private val logger = AndroidCrashLogger()

    actual fun d(source: String, message: String, props: Map<String, String>?) =
        logger.d(source, message, props)

    actual suspend fun logError(
        response: HttpResponse,
        source: String,
        additionalProperties: Map<String, String>?
    ) =
        logger.logError(response, source, additionalProperties)

    actual fun logError(throwable: Throwable, properties: MutableMap<String, String>) =
        logger.logError(throwable, properties)

    actual fun logError(throwable: Throwable, source: String) {
        logError(throwable, hashMapOf("Source" to source))
    }

    actual fun logError(
        throwable: Throwable,
        source: String,
        properties: MutableMap<String, String>
    ) =
        logError(throwable, properties.apply { this["Source"] = source })

    actual suspend fun logError(response: HttpResponse, source: String) =
        logError(response, source, null)
}

actual object DeviceProperties {
    actual fun fill(properties: MutableMap<String, String>) {
        properties["StoreFlavor"] = "android-store"
        properties["DeviceManufacturer"] = Build.MANUFACTURER
        properties["DeviceModel"] = Build.MODEL
        properties["DeviceBrand"] = Build.BRAND
        properties["DeviceProduct"] = Build.PRODUCT
        properties["OSVersion"] = Build.VERSION.RELEASE
        properties["SDKVersion"] = Build.VERSION.SDK_INT.toString()
    }
}
