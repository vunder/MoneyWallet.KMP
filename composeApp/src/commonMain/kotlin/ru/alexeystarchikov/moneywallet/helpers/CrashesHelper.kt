package ru.alexeystarchikov.moneywallet.helpers

import io.ktor.client.statement.HttpResponse

expect object CrashesHelper {
    fun d(source: String, message: String, props: Map<String, String>? = null)

    suspend fun logError(response: HttpResponse, source: String)

    suspend fun logError(
        response: HttpResponse,
        source: String,
        additionalProperties: Map<String, String>?
    )

    fun logError(throwable: Throwable, source: String)

    fun logError(throwable: Throwable, source: String, properties: MutableMap<String, String>)

    fun logError(
        throwable: Throwable,
        properties: MutableMap<String, String>
    )
}