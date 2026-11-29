package ru.alexeystarchikov.moneywallet.synchronization.data.service

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.io.IOException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppleTokenProxyClientTest {
    private val url = "https://api.test/auth/apple/token"
    private var lastBody: JsonObject? = null

    private fun client(status: HttpStatusCode, body: String) = AppleTokenProxyClient(
        HttpClient(MockEngine { req ->
            assertEquals(url, req.url.toString())
            assertEquals(HttpMethod.Post, req.method)
            lastBody = Json.decodeFromString<JsonObject>(req.body.toByteArray().decodeToString())
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }),
        url
    )

    @Test
    fun exchange_sendsCodeGrantAndParsesAppleResponse() = runTest {
        val r = client(HttpStatusCode.OK, """{"id_token":"idt","refresh_token":"rt","access_token":"at"}""").exchangeCode("c1")
        assertEquals(mapOf("grant_type" to "authorization_code", "code" to "c1"), lastBody!!.mapValues { it.value.jsonPrimitive.content })
        assertEquals("idt", r!!.identityToken)
        assertEquals("rt", r.refreshToken)
    }

    @Test
    fun refresh_sendsRefreshGrant() = runTest {
        val r = client(HttpStatusCode.OK, """{"id_token":"idt2"}""").refresh("rt")
        assertEquals(mapOf("grant_type" to "refresh_token", "refresh_token" to "rt"), lastBody!!.mapValues { it.value.jsonPrimitive.content })
        assertEquals("idt2", r!!.identityToken)
    }

    @Test
    fun appleError_isPassedThrough() = runTest {
        val r = client(HttpStatusCode.BadRequest, """{"error":"invalid_grant"}""").refresh("rt")
        assertEquals("invalid_grant", r!!.error)
    }

    @Test
    fun proxyFailureWithoutJson_returnsNull() = runTest {
        assertNull(client(HttpStatusCode.BadGateway, "oops").exchangeCode("c"))
    }

    @Test
    fun networkFailure_returnsNull() = runTest {
        val c = AppleTokenProxyClient(HttpClient(MockEngine { throw IOException("down") }), url)
        assertNull(c.refresh("rt"))
    }
}
