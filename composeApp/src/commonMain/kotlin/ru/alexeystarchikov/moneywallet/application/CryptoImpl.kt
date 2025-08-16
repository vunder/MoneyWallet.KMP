package ru.alexeystarchikov.moneywallet.application

import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.DelicateCryptographyApi
import dev.whyoleg.cryptography.algorithms.AES
import kotlinx.coroutines.runBlocking
import kotlinx.io.Sink
import kotlinx.io.Source
import ru.alexeystarchikov.moneywallet.domain.Crypto
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

expect fun getCrypto(): Crypto

@OptIn(ExperimentalEncodingApi::class, DelicateCryptographyApi::class)
class CryptoImpl : Crypto {
    private val KEY_DERIVATION_ALGORITHM = "PBKDF2WithHmacSHA1"
    private val CIPHER_ALGORITHM = "AES/CBC/PKCS5PADDING"
    private val KEY_LENGTH = 32
    private val ITERATION_COUNT = 1000
    private val KEY = Base64.decode("0l9mXwgZ8MMRPg1Cc5bFGA+VX0LwkpO9omj86HDfdX4=")
    private val SALT = Base64.decode("0l9mXwgZ8MMRPg1Cc5bFGA==")

    override fun encrypt(text: String): String = runBlocking {
        val provider = CryptographyProvider.Default
        val aesCbc = provider.get(AES.CBC)
        val key = aesCbc.keyDecoder().decodeFromByteArray(AES.Key.Format.RAW, KEY)
        val utf8EncryptedData = key.cipher().encryptWithIv(SALT, text.encodeToByteArray())
        return@runBlocking Base64.encode(utf8EncryptedData)
    }

    override fun encrypt(inputStream: Source, outputStream: Sink): Boolean = runBlocking {
        outputStream.transferFrom(inputStream)
//        val provider = CryptographyProvider.Default
//        val aesCbc = provider.get(AES.CBC)
//        val key = aesCbc.keyDecoder().decodeFromByteArray(AES.Key.Format.RAW, KEY)
//        key.cipher().encryptingSourceWithIv(SALT, inputStream).use { encryptedSource ->
//            outputStream.transferFrom(encryptedSource)
//        }
        return@runBlocking true
    }

    override fun decrypt(encryptedText: String?): String = runBlocking {
        if (encryptedText.isNullOrBlank())
            return@runBlocking ""

        val provider = CryptographyProvider.Default
        val aesCbc = provider.get(AES.CBC)
        val key = aesCbc.keyDecoder().decodeFromByteArray(AES.Key.Format.RAW, KEY)
        val utf8DecryptedData = key.cipher().decryptWithIv(SALT, Base64.decode(encryptedText))
        return@runBlocking utf8DecryptedData.decodeToString()
    }

    override fun decrypt(inputStream: Source, outputStream: Sink) = runBlocking {
        val provider = CryptographyProvider.Default
        val aesCbc = provider.get(AES.CBC)
        val key = aesCbc.keyDecoder().decodeFromByteArray(AES.Key.Format.RAW, KEY)
        key.cipher().decryptingSourceWithIv(SALT, inputStream).use { decryptedSource ->
            outputStream.transferFrom(decryptedSource)
        }
        Unit
    }
}
