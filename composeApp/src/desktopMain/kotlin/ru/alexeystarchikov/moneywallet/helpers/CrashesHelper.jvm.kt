package ru.alexeystarchikov.moneywallet.helpers

import io.ktor.client.statement.HttpResponse
import ru.alexeystarchikov.moneywallet.JVMCrashLogger
import ru.alexeystarchikov.moneywallet.Log

actual object CrashesHelper {
    private val logger = JVMCrashLogger()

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
        properties["StoreFlavor"] = "jvm-desktop"
        properties["OSName"] = System.getProperty("os.name")
        properties["OSVersion"] = System.getProperty("os.version")
        properties["OSArch"] = System.getProperty("os.arch")
        properties["JavaVersion"] = System.getProperty("java.version")
        properties["JavaVmName"] = System.getProperty("java.vm.name")
        properties["JavaVmVersion"] = System.getProperty("java.vm.version")
        properties["JavaRuntimeVersion"] = System.getProperty("java.runtime.version")
    }
}
