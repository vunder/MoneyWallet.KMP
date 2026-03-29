package ru.alexeystarchikov.moneywallet

import io.ktor.client.statement.HttpResponse

interface CrashLogger {
    fun d(source: String, message: String, props: Map<String, String>? = null)

    fun logError(
        throwable: Throwable,
        properties: MutableMap<String, String>
    )

    fun logError(throwable: Throwable, source: String) =
        logError(throwable, hashMapOf("Source" to source))

    fun logError(
        throwable: Throwable,
        source: String,
        properties: MutableMap<String, String>
    ) =
        logError(throwable, properties.apply { this["Source"] = source })

    suspend fun logError(response: HttpResponse, source: String) =
        logError(response, source, null)

    suspend fun logError(
        response: HttpResponse,
        source: String,
        additionalProperties: Map<String, String>?
    )
}
