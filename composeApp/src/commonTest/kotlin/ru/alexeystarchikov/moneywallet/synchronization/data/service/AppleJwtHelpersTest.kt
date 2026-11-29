package ru.alexeystarchikov.moneywallet.synchronization.data.service

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.toInstant

@OptIn(ExperimentalEncodingApi::class)
class AppleJwtHelpersTest {

    private fun buildFakeToken(sub: String, exp: Long): String {
        val payload = """{"sub":"$sub","iss":"https://appleid.apple.com","aud":"com.test","exp":$exp}"""
        val encoded = Base64.encode(payload.encodeToByteArray())
        return "fakehdr.$encoded.fakesig"
    }

    @Test
    fun appleNonceMatches_trueOnlyForSameNonce() {
        val payload = Base64.encode("""{"sub":"u","nonce":"n1"}""".encodeToByteArray())
        val token = "h.$payload.s"
        kotlin.test.assertTrue(appleNonceMatches(token, "n1"))
        kotlin.test.assertFalse(appleNonceMatches(token, "n2"))
        kotlin.test.assertFalse(appleNonceMatches(buildFakeToken("u", 1L), "n1"))
    }

    @Test
    fun parseAppleJwtClaim_returnsSub() {
        val token = buildFakeToken("user123", 9999999999L)
        assertEquals("user123", parseAppleJwtClaim(token, "sub"))
    }

    @Test
    fun parseAppleJwtClaim_returnsIssuer() {
        val token = buildFakeToken("user123", 9999999999L)
        assertEquals("https://appleid.apple.com", parseAppleJwtClaim(token, "iss"))
    }

    @Test
    fun parseAppleJwtClaim_returnsNullForMissingClaim() {
        val token = buildFakeToken("user123", 9999999999L)
        assertNull(parseAppleJwtClaim(token, "nonexistent"))
    }

    @Test
    fun parseAppleJwtClaim_returnsNullForTooFewParts() {
        assertNull(parseAppleJwtClaim("onepart", "sub"))
    }

    @Test
    fun parseAppleJwtClaim_returnsNullForUndecodablePayload() {
        assertNull(parseAppleJwtClaim("not.a.valid.jwt.at.all.with.too.many.parts", "sub"))
    }

    @Test
    fun parseAppleJwtClaim_returnsNullForEmptyToken() {
        assertNull(parseAppleJwtClaim("", "sub"))
    }

    @Test
    fun parseAppleJwtExpiration_returnsExpiration() {
        val expSeconds = 2000000000L
        val token = buildFakeToken("user123", expSeconds)
        val result = parseAppleJwtExpiration(token)
        // Convert back to epoch seconds using the same timezone the implementation uses,
        // avoiding any dependency on which timezone the test machine is in.
        val resultEpochSeconds = result
            ?.toInstant(kotlinx.datetime.TimeZone.currentSystemDefault())
            ?.epochSeconds
        assertEquals(expSeconds, resultEpochSeconds)
    }

    @Test
    fun parseAppleJwtExpiration_returnsNullForMissingExp() {
        val payload = """{"sub":"user123","iss":"https://appleid.apple.com"}"""
        val encoded = Base64.encode(payload.encodeToByteArray())
        val token = "fakehdr.$encoded.fakesig"
        assertNull(parseAppleJwtExpiration(token))
    }

    @Test
    fun parseAppleJwtExpiration_returnsNullForMalformedToken() {
        assertNull(parseAppleJwtExpiration("onlyonepart"))
    }
}
