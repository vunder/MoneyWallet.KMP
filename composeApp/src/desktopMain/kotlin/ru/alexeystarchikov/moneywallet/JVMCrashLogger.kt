package ru.alexeystarchikov.moneywallet

import io.ktor.client.statement.HttpResponse
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DeviceProperties
import ru.alexeystarchikov.moneywallet.helpers.logResponse
import ru.alexeystarchikov.moneywallet.helpers.logThrowable
import ru.alexeystarchikov.moneywallet.helpers.prepareThrowableProperties
import ru.alexeystarchikov.moneywallet.measure.MeasureSdk

internal class JVMCrashLogger : CrashLogger {
    override fun d(source: String, message: String, props: Map<String, String>?) {
        val exception = Exception(message)
        exception.stackTrace = Thread.currentThread().stackTrace
            .drop(2)
            .dropWhile { it.className == CrashesHelper::class.java.name }
            .toTypedArray()
        logError(exception, source, (props ?: emptyMap()).toMutableMap())
    }

    override fun logError(throwable: Throwable, properties: MutableMap<String, String>) {
        properties.prepareThrowableProperties(throwable)
        properties["localizedMessage"] = throwable.localizedMessage ?: ""

        Log.e("CrashesHelper", "Logging error ${throwable::class.qualifiedName}")
        BuildKonfig.MSAL_CLIENT_ID
        Log.e(
            "CrashesHelper",
            properties.toList().joinToString("\n") { "${it.first}=${it.second}" })
        Log.e("CrashesHelper", "Logging error: ${throwable.message}", throwable)
        MeasureSdk.sendCrashReport(throwable, properties)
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
            .dropWhile { it.className == CrashesHelper::class.java.name }
            .toTypedArray()
        throwable.logThrowable(properties)

        Log.e("CrashesHelper", "Logging response", throwable)
        logError(throwable, properties)
    }
}
