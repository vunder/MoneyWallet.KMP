package ru.alexeystarchikov.moneywallet

import android.util.Log
import io.ktor.client.statement.HttpResponse
import ru.alexeystarchikov.moneywallet.helpers.DeviceProperties
import ru.alexeystarchikov.moneywallet.helpers.buildDescription
import ru.alexeystarchikov.moneywallet.helpers.logResponse
import ru.alexeystarchikov.moneywallet.helpers.logThrowable
import ru.alexeystarchikov.moneywallet.helpers.prepareThrowableProperties
import sh.measure.android.Measure
import sh.measure.android.attributes.AttributesBuilder

internal class AndroidCrashLogger : CrashLogger {
    override fun d(
        source: String,
        message: String,
        props: Map<String, String>?
    ) {
        val exception = Exception(message)
        exception.stackTrace = Thread.currentThread().stackTrace
            .drop(2)
            .dropWhile { it.className == AndroidCrashLogger::class.java.name }
            .toTypedArray()
        logError(exception, source, (props ?: emptyMap()).toMutableMap())
    }

    override fun logError(
        throwable: Throwable,
        properties: MutableMap<String, String>
    ) {
        properties.prepareThrowableProperties(throwable)
        properties["localizedMessage"] = throwable.localizedMessage ?: ""

        Log.e("CrashesHelper", "Logging error")
        Log.e(
            "CrashesHelper",
            properties.toList().joinToString("\n") { "${it.first}=${it.second}" })
        Log.e("CrashesHelper", "Logging error: ${throwable.message}", throwable)
        trackBugReport(throwable, properties)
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
        throwable.stackTrace = Thread.currentThread().stackTrace
            .drop(2)
            .dropWhile { it.className == AndroidCrashLogger::class.java.name }
            .toTypedArray()
        throwable.logThrowable(properties)

        Log.e("CrashesHelper", "Logging response", throwable)

        logError(throwable, properties)
    }

    private fun trackBugReport(throwable: Throwable, properties: Map<String, String>) {
        val attributes = AttributesBuilder().apply {
            filterAndTruncateProperties(properties).forEach { put(it.key, it.value) }
        }.build()
        Measure.trackHandledException(throwable, attributes)
        Measure.trackEvent(
            "exception_details",
            attributes
        )
//        MsrAttachment("attributes", "", "layout_snapshot_json")
        Measure.trackBugReport(
            description = buildDescription(throwable, properties),
            attributes = attributes
        )
    }

    private fun filterAndTruncateProperties(properties: Map<String, String>): Map<String, String> =
        properties.filter { it.value.isNotBlank() }.mapValues {
            if (it.value.length > 255) it.value.substring(0..255) else it.value
        }
}
