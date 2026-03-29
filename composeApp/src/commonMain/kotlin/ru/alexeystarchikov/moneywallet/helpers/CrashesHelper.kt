package ru.alexeystarchikov.moneywallet.helpers

import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.content.OutgoingContent

expect object CrashesHelper {
    fun d(source: String, message: String, props: Map<String, String>? = null)

    suspend fun logError(response: HttpResponse, source: String)

    suspend fun logError(
        response: HttpResponse,
        source: String,
        additionalProperties: Map<String, String>?
    )

    fun logError(
        throwable: Throwable,
        properties: MutableMap<String, String>
    )

    fun logError(
        throwable: Throwable,
        source: String
    )

    fun logError(
        throwable: Throwable,
        source: String,
        properties: MutableMap<String, String>
    )
}

expect object DeviceProperties {
    fun fill(properties: MutableMap<String, String>)
}

internal suspend fun HttpResponse.logResponse(properties: MutableMap<String, String>) {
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
}

internal fun HttpResponse.logParams(properties: MutableMap<String, String>) {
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

internal fun Throwable.logThrowable(properties: MutableMap<String, String>) {
    properties["stacktrace"] = this.stackTraceToString()
    properties["javaClass"] = this::class.qualifiedName ?: ""
}

internal fun buildDescription(throwable: Throwable, properties: Map<String, String>) =
    buildString {
        append(throwable.message ?: "logError-Throwable")
        properties["Source"]?.let {
            append(" - ")
            append(it)
        }
    }

internal fun filterAndTruncateProperties(properties: Map<String, String>): Map<String, String> =
    properties.filter { it.value.isNotBlank() }.mapValues {
        if (it.value.length > 256) it.value.substring(0..255) else it.value
    }

internal fun MutableMap<String, String>.prepareThrowableProperties(throwable: Throwable) {
    DeviceProperties.fill(this)
    this["message"] = throwable.message ?: ""
    this["cause"] = throwable.cause?.toString() ?: ""
    throwable.logThrowable(this)
}
