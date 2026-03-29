package ru.alexeystarchikov.moneywallet.helpers

import io.ktor.client.statement.HttpResponse
import platform.Foundation.NSThread
import platform.UIKit.UIDevice
import ru.alexeystarchikov.moneywallet.IOSCrashLogger

actual object CrashesHelper {
    private val logger = IOSCrashLogger()

    actual fun d(source: String, message: String, props: Map<String, String>?) =
        logger.d(source, message, props)

    actual suspend fun logError(
        response: HttpResponse,
        source: String,
        additionalProperties: Map<String, String>?
    ) {
        val properties = hashMapOf("Source" to source).apply {
            DeviceProperties.fill(this)
            additionalProperties?.let { putAll(it) }
        }
        response.logResponse(properties)

        val throwable = Exception("Request error")
        properties["ns-stacktrace"] = NSThread.callStackSymbols.joinToString("\n") { it.toString() }
        throwable.logThrowable(properties)

        logger.logError(throwable, properties)
    }

    actual fun logError(throwable: Throwable, properties: MutableMap<String, String>) =
        logger.logError(throwable, properties)

    actual fun logError(
        throwable: Throwable,
        source: String
    ) {
        logError(throwable, hashMapOf("Source" to source))
    }

    actual fun logError(
        throwable: Throwable,
        source: String,
        properties: MutableMap<String, String>
    ) {
        properties["Source"] = source
        logError(throwable, properties)
    }

    actual suspend fun logError(response: HttpResponse, source: String) =
        logError(response, source, null)
}

actual object DeviceProperties {
    actual fun fill(properties: MutableMap<String, String>) {
        properties["StoreFlavor"] = "apple-store"
        properties["DeviceName"] = UIDevice.currentDevice.name
        properties["DeviceDescription"] = UIDevice.currentDevice.description ?: ""
        properties["DeviceModel"] = UIDevice.currentDevice.model
        properties["DeviceLocalizedModel"] = UIDevice.currentDevice.localizedModel
        properties["DeviceSystemName"] = UIDevice.currentDevice.systemName
        properties["DeviceSystemVersion"] = UIDevice.currentDevice.systemVersion
    }
}
