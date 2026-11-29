package ru.alexeystarchikov.moneywallet.synchronization.data.service

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import ru.alexeystarchikov.moneywallet.Log

@Serializable
data class AppleTokenResponse(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("id_token") val identityToken: String? = null,
    @SerialName("error") val error: String? = null
)

/** Backend proxy for Apple's token endpoint: the server adds the client secret, so the app never holds the Apple key. */
class AppleTokenProxyClient(private val client: HttpClient, private val url: String) {

    /** Apple's response (including `error`), or null when the proxy is unreachable or returned no Apple JSON. */
    suspend fun exchangeCode(code: String) = post("authorization_code", "code", code)

    suspend fun refresh(refreshToken: String) = post("refresh_token", "refresh_token", refreshToken)

    private suspend fun post(grant: String, field: String, value: String): AppleTokenResponse? = try {
        val response = client.post(url) {
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("grant_type", grant); put(field, value) }.toString())
        }
        json.decodeFromString<AppleTokenResponse>(response.bodyAsText())
    } catch (ex: CancellationException) {
        throw ex
    } catch (ex: Exception) {
        // never log the request: it carries a code or refresh token
        Log.e(TAG, "Apple token proxy call failed ($grant): ${ex::class.simpleName}")
        null
    }

    private companion object {
        const val TAG = "AppleTokenProxyClient"
        val json = Json { ignoreUnknownKeys = true }
    }
}
