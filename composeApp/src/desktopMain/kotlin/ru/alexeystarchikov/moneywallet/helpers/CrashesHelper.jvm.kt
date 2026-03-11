package ru.alexeystarchikov.moneywallet.helpers

import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.content.OutgoingContent
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.measure.MeasureSdk

actual object CrashesHelper {
    actual fun d(source: String, message: String, props: Map<String, String>?) {
        val exception = Exception(message)
        exception.stackTrace = Thread.currentThread().stackTrace
            .drop(2)
            .dropWhile { it.className == CrashesHelper::class.java.name }
            .toTypedArray()
        logError(exception, source, (props ?: emptyMap()).toMutableMap())
    }

    @JvmStatic
    actual suspend fun logError(response: HttpResponse, source: String) =
        logError(response, source, null as Map<String, String>?)

    @JvmStatic
    actual suspend fun logError(
        response: HttpResponse,
        source: String,
        additionalProperties: Map<String, String>?
    ) {
        val properties = hashMapOf("Source" to source).apply {
            fillDeviceProperties()
            additionalProperties?.let { putAll(it) }
        }
        response.logResponse(properties)
//
        val throwable: Throwable = Exception("Request error")
        throwable.stackTrace = Thread.currentThread().stackTrace
            .drop(2)
            .dropWhile { it.className == CrashesHelper::class.java.name }
            .toTypedArray()

        Log.e("CrashesHelper", "Logging response", throwable)
        throwable.log(properties)
        MeasureSdk.sendCrashReport(throwable, properties)
//        Crashes.trackError(throwable, properties.filter { it.value.isNotBlank() }, logs)
//        Measure.trackHandledException(throwable)
//        Measure.trackEvent(
//            "exception_details",
//            properties.filter { it.value.isNotBlank() }.mapValues {
//                StringAttr(if (it.value.length > 256) it.value.substring(0..255) else it.value)
//            }
//        )
//        Measure.trackBugReport("logError-HttpResponse", attributes = attributes)
    }

    @JvmStatic
    actual fun logError(throwable: Throwable, source: String) {
        val properties = hashMapOf("Source" to source)
        logError(throwable, properties)
    }

    @JvmStatic
    actual fun logError(throwable: Throwable, source: String, properties: MutableMap<String, String>) {
        properties["Source"] = source
        logError(throwable, properties)
    }

//    @JvmStatic
//    fun logError(throwable: Throwable, properties: MutableMap<String, String>) =
//        logError(throwable, properties, null)

    @JvmStatic
    actual fun logError(
        throwable: Throwable,
        properties: MutableMap<String, String>
    ) {
        properties.fillDeviceProperties()
        properties["localizedMessage"] = throwable.localizedMessage ?: ""
        properties["message"] = throwable.message ?: ""
        properties["cause"] = throwable.cause?.toString() ?: ""

        Log.e("CrashesHelper", "Logging error ${throwable::class.qualifiedName}")
        BuildKonfig.MSAL_CLIENT_ID
        Log.e(
            "CrashesHelper",
            properties.toList().joinToString("\n") { "${it.first}=${it.second}" })
        Log.e("CrashesHelper", "Logging error: ${throwable.message}", throwable)
        throwable.log(properties)
        MeasureSdk.sendCrashReport(throwable, properties)
//        Crashes.trackError(throwable, properties.filter { it.value.isNotBlank() }, logs)
//        Measure.trackHandledException(throwable)
//        Measure.trackEvent(
//            "exception_details",
//            properties.filter { it.value.isNotBlank() }.mapValues {
//                StringAttr(if (it.value.length > 256) it.value.substring(0..255) else it.value)
//            }
//        )
//        Measure.trackBugReport("logError-Throwable", attributes = attributes)
    }

    private suspend fun HttpResponse.logResponse(
        properties: MutableMap<String, String>
    ) {//}: Map<String, String>? {
        logParams(properties)

        var responseBody = ""
        try {
            responseBody = this.bodyAsText()
            properties["Response body"] = responseBody
        } catch (e: Exception) {
            properties["Response body"] = "<Cannot read body>: $e"
        }
        var requestBody = ""
        if (request.content is OutgoingContent.ByteArrayContent) {
            requestBody = (request.content as OutgoingContent.ByteArrayContent).bytes()
                .decodeToString()
            properties["Request body"] = requestBody
        }
//        return if (responseBody.isNotBlank() || requestBody.isNotBlank())
//            mapOf(
//                "request.txt" to requestBody,
//                "response.txt" to responseBody
//            ).filter { it.value.isNotBlank() }
//        else
//            null
    }

    private fun HttpResponse.logParams(properties: MutableMap<String, String>) {
        properties["Url"] = this.request.url.toString()
        for (headerName in this.request.headers.names()) {
            val headerValue = this.request.headers[headerName] ?: ""
            val value = if (headerName == "Authorization") {
                headerValue.split(' ').let {
                    if (it.size > 1)
                        it[1].substring(0, 10) + "*"
                    else if (headerValue.length > 3)
                        headerValue.substring(0, 10) + "*"
                    else
                        headerValue
                }
            } else
                headerValue
            properties["Header \"$headerName\""] = value
        }
        properties["Response code"] = this.status.value.toString()
        properties["Response description"] = this.status.description
        properties["Request method"] = this.request.method.value
    }

    private fun Throwable.log(properties: MutableMap<String, String>) {
        properties["stacktrace"] = this.stackTrace.joinToString("\n")
        properties["javaClass"] = this.javaClass.name
    }

    fun MutableMap<String, String>.fillDeviceProperties() {
        this["StoreFlavor"] = "apple-store"
        this["OSName"] = System.getProperty("os.name")
        this["OSVersion"] = System.getProperty("os.version")
        this["OSArch"] = System.getProperty("os.arch")
        this["JavaVersion"] = System.getProperty("java.version")
        this["JavaVmName"] = System.getProperty("java.vm.name")
        this["JavaVmVersion"] = System.getProperty("java.vm.version")
        this["JavaRuntimeVersion"] = System.getProperty("java.runtime.version")
    }
}
