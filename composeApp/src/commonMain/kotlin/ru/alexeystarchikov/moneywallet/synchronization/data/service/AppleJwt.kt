package ru.alexeystarchikov.moneywallet.synchronization.data.service

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import ru.alexeystarchikov.moneywallet.CrashLogger
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Instant

@OptIn(ExperimentalEncodingApi::class)
internal fun parseAppleJwtClaim(token: String, claim: String, crashLogger: CrashLogger? = null): String? = try {
    val parts = token.split('.')
    if (parts.size < 2) null
    else {
        val decoded = Base64.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(parts[1])
        val obj = Json.decodeFromString<JsonObject>(decoded.decodeToString())
        obj[claim]?.toString()?.trim('"')
    }
} catch (ex: Throwable) {
    crashLogger?.logError(ex, "AppleJwt.parseAppleJwtClaim")
    null
}

internal fun appleNonceMatches(idToken: String, nonce: String): Boolean =
    parseAppleJwtClaim(idToken, "nonce") == nonce

@OptIn(ExperimentalEncodingApi::class)
internal fun parseAppleJwtExpiration(token: String, crashLogger: CrashLogger? = null): LocalDateTime? = try {
    val parts = token.split('.')
    if (parts.size < 2) null
    else {
        val decoded = Base64.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(parts[1])
        val obj = Json.decodeFromString<JsonObject>(decoded.decodeToString())
        val exp = obj["exp"]?.toString()?.toLongOrNull() ?: return null
        Instant.fromEpochSeconds(exp).toLocalDateTime(TimeZone.currentSystemDefault())
    }
} catch (ex: Throwable) {
    crashLogger?.logError(ex, "AppleJwt.parseAppleJwtExpiration")
    null
}
