package ru.alexeystarchikov.moneywallet

import io.ktor.client.statement.HttpResponse
import platform.Foundation.NSThread
import ru.alexeystarchikov.moneywallet.application.AppTracker
import ru.alexeystarchikov.moneywallet.helpers.DeviceProperties
import ru.alexeystarchikov.moneywallet.helpers.buildDescription
import ru.alexeystarchikov.moneywallet.helpers.filterAndTruncateProperties
import ru.alexeystarchikov.moneywallet.helpers.logResponse
import ru.alexeystarchikov.moneywallet.helpers.logThrowable
import ru.alexeystarchikov.moneywallet.helpers.prepareThrowableProperties

internal class IOSCrashLogger : CrashLogger {
    override fun d(source: String, message: String, props: Map<String, String>?) {
        val properties = (props ?: emptyMap()).toMutableMap()
        properties["stacktrace"] = NSThread.callStackSymbols.joinToString("\n") { it.toString() }
        properties["source"] = source
        AppTracker.trackEventWithMeasure("debug_event", filterAndTruncateProperties(properties))
    }

    override fun logError(throwable: Throwable, properties: MutableMap<String, String>) {
        properties.prepareThrowableProperties(throwable)

        Log.e("CrashesHelper", "Logging error ${throwable::class.qualifiedName}")
        Log.e(
            "CrashesHelper",
            properties.toList().joinToString("\n") { "${it.first}=${it.second}" })
        Log.e("CrashesHelper", "Logging error: ${throwable.message}", throwable)

        AppTracker.trackEventWithMeasure(
            "exception_details",
            filterAndTruncateProperties(properties)
        )
        AppTracker.trackErrorWithMeasure(
            throwable,
            filterAndTruncateProperties(properties),
            buildDescription(throwable, properties)
        )
    }

    override suspend fun logError(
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

        logError(throwable, properties)
    }
}
