package ru.alexeystarchikov.moneywallet.synchronization.data.service

import com.nimbusds.jwt.SignedJWT
import java.security.KeyPairGenerator
import java.security.interfaces.ECPrivateKey
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JVMAppleClientSecretGeneratorTest {

    private fun generateTestKey(): String {
        val gen = KeyPairGenerator.getInstance("EC")
        gen.initialize(256)
        return Base64.getEncoder().encodeToString(gen.generateKeyPair().private.encoded)
    }

    @Test
    fun generatesES256Algorithm() {
        val jwt = SignedJWT.parse(
            JVMAppleClientSecretGenerator.generate("TEAM", "com.test", "KEY1", generateTestKey())
        )
        assertEquals("ES256", jwt.header.algorithm.name)
    }

    @Test
    fun embedsKeyId() {
        val jwt = SignedJWT.parse(
            JVMAppleClientSecretGenerator.generate("TEAM", "com.test", "KEY1", generateTestKey())
        )
        assertEquals("KEY1", jwt.header.keyID)
    }

    @Test
    fun embedsTeamIdAsIssuer() {
        val jwt = SignedJWT.parse(
            JVMAppleClientSecretGenerator.generate("MYTEAM", "com.test", "KEY1", generateTestKey())
        )
        assertEquals("MYTEAM", jwt.jwtClaimsSet.issuer)
    }

    @Test
    fun embedsServicesIdAsSubject() {
        val jwt = SignedJWT.parse(
            JVMAppleClientSecretGenerator.generate("TEAM", "com.my.service", "KEY1", generateTestKey())
        )
        assertEquals("com.my.service", jwt.jwtClaimsSet.subject)
    }

    @Test
    fun setsAppleAudience() {
        val jwt = SignedJWT.parse(
            JVMAppleClientSecretGenerator.generate("TEAM", "com.test", "KEY1", generateTestKey())
        )
        assertTrue(jwt.jwtClaimsSet.audience.contains("https://appleid.apple.com"))
    }

    @Test
    fun expiresInApproximatelyFiveMinutes() {
        val before = System.currentTimeMillis()
        val jwt = SignedJWT.parse(
            JVMAppleClientSecretGenerator.generate("TEAM", "com.test", "KEY1", generateTestKey())
        )
        val expiryMs = jwt.jwtClaimsSet.expirationTime.time
        val expectedExpiry = before + 5 * 60 * 1000L
        assertTrue(expiryMs in (expectedExpiry - 2000)..(expectedExpiry + 2000))
    }
}
