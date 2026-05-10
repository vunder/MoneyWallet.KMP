package ru.alexeystarchikov.moneywallet.synchronization.data.service

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.ECDSASigner
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import java.security.KeyFactory
import java.security.interfaces.ECPrivateKey
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64
import java.util.Date

object AndroidAppleClientSecretGenerator {

    fun generate(teamId: String, servicesId: String, keyId: String, privateKeyBase64: String): String {
        val privateKey = try {
            val keyBytes = Base64.getDecoder().decode(privateKeyBase64)
            KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(keyBytes)) as ECPrivateKey
        } catch (ex: Exception) {
            throw IllegalArgumentException("Invalid Apple private key configuration: ${ex.message}", ex)
        }

        val now = System.currentTimeMillis()
        val header = JWSHeader.Builder(JWSAlgorithm.ES256).keyID(keyId).build()
        val claims = JWTClaimsSet.Builder()
            .issuer(teamId)
            .subject(servicesId)
            .audience("https://appleid.apple.com")
            .issueTime(Date(now))
            .expirationTime(Date(now + 5 * 60 * 1000L))
            .build()

        val jwt = SignedJWT(header, claims)
        jwt.sign(ECDSASigner(privateKey))
        return jwt.serialize()
    }
}
