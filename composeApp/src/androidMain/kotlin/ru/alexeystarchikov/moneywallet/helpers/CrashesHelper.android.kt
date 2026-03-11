package ru.alexeystarchikov.moneywallet.helpers

import android.util.Log
import com.microsoft.identity.common.java.nativeauth.providers.requests.NativeAuthRequest.Companion.toJsonString
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.content.OutgoingContent
import kotlinx.serialization.json.Json
import sh.measure.android.Measure
import sh.measure.android.MsrAttachment
import sh.measure.android.attributes.AttributesBuilder
import sh.measure.android.attributes.StringAttr
import java.io.File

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

        val throwable: Throwable = Exception("Request error")
        throwable.stackTrace = Thread.currentThread().stackTrace
            .drop(2)
            .dropWhile { it.className == CrashesHelper::class.java.name }
            .toTypedArray()

        Log.e("CrashesHelper", "Logging response", throwable)
        throwable.log(properties)
        val attributes = AttributesBuilder().apply {
            properties
                .filter { it.value.isNotBlank() }
                .forEach { this.put(it.key, it.value) }
        }.build()
        Measure.trackHandledException(throwable, attributes)
        Measure.trackEvent(
            "exception_details",
            properties.filter { it.value.isNotBlank() }.mapValues {
                StringAttr(if (it.value.length > 256) it.value.substring(0..255) else it.value)
            }
        )
        val description = buildDescription(throwable, properties)
//        val file = File.createTempFile("msr", null)
//        file.writeText(Json.encodeToString(properties))
        Measure.trackBugReport(
            description = description,
            attributes = attributes,
//            attachments = listOf(
//                MsrAttachment("props", file.absolutePath, "text/plain")
//            )
        )
    }

    @JvmStatic
    actual fun logError(throwable: Throwable, source: String) {
        val properties = hashMapOf("Source" to source)
        logError(throwable, properties)
    }

    @JvmStatic
    actual fun logError(
        throwable: Throwable,
        source: String,
        properties: MutableMap<String, String>
    ) {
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

        Log.e("CrashesHelper", "Logging error")
        Log.e(
            "CrashesHelper",
            properties.toList().joinToString("\n") { "${it.first}=${it.second}" })
        Log.e("CrashesHelper", "Logging error: ${throwable.message}", throwable)
        throwable.log(properties)
        val attributes = AttributesBuilder().apply {
            properties
                .filter { it.value.isNotBlank() }
                .forEach { this.put(it.key, it.value) }
        }.build()
        Measure.trackHandledException(throwable, attributes)
        Measure.trackEvent(
            "exception_details",
            properties.filter { it.value.isNotBlank() }.mapValues {
                StringAttr(if (it.value.length > 256) it.value.substring(0..255) else it.value)
            }
        )
        val description = buildDescription(throwable, properties)
//        val file = File.createTempFile("msr", null)
//        file.writeText(Json.encodeToString(properties))
        Measure.trackBugReport(
            description = description,
            attributes = attributes,
//            attachments = listOf(
//                MsrAttachment("props", file.absolutePath, "text/plain")
//            )
        )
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

    private fun buildDescription(throwable: Throwable, properties: MutableMap<String, String>) =
        buildString {
            append(throwable.message ?: "logError-Throwable")
            properties["Source"]?.let {
                append(" - ")
                append(it)
            }
        }
}
