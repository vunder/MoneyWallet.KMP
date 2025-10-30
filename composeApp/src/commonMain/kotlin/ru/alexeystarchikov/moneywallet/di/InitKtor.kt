package ru.alexeystarchikov.moneywallet.di

import io.ktor.client.HttpClientConfig
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.core.scope.Scope

/**
 * Add ContentNegotiation, HttpCookies and HttpRequestRetry
 */
fun HttpClientConfig<*>.initKtor(scope: Scope) {
    install(ContentNegotiation) {
        json(scope.get<Json>())
    }
    install(HttpCookies)
    install(HttpRequestRetry) {
        maxRetries = 5
        retryOnExceptionIf { request, cause ->
            cause is SocketTimeoutException
                    || cause is HttpRequestTimeoutException
        }
        exponentialDelay()
    }
}