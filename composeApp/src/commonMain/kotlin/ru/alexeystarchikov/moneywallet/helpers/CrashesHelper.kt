package ru.alexeystarchikov.moneywallet.helpers

import io.ktor.client.statement.HttpResponse

expect object CrashesHelper {
    fun d(source: String, message: String, props: Map<String, String>? = null)

    @JvmStatic
    suspend fun logError(response: HttpResponse, source: String)

    @JvmStatic
    suspend fun logError(
        response: HttpResponse,
        source: String,
        additionalProperties: Map<String, String>?
    )

    @JvmStatic
    fun logError(throwable: Throwable, source: String)

    @JvmStatic
    fun logError(throwable: Throwable, source: String, properties: MutableMap<String, String>)

    @JvmStatic
    fun logError(
        throwable: Throwable,
        properties: MutableMap<String, String>
    )
}