package ru.alexeystarchikov.moneywallet.application

import kotlinx.io.RawSink
import kotlinx.io.RawSource
import ru.alexeystarchikov.moneywallet.domain.Crypto
import ru.alexeystarchikov.moneywallet.domain.Progress

actual fun getCrypto(): Crypto = CryptoImpl()

actual class CryptoImpl : Crypto {
    override fun encrypt(text: String): String {
        TODO("Not yet implemented")
    }

    override fun encrypt(inputStream: RawSource, outputStream: RawSink): Boolean {
        TODO("Not yet implemented")
    }

    override fun decrypt(encryptedText: String?): String {
        TODO("Not yet implemented")
    }

    override fun decrypt(inputStream: RawSource, outputStream: RawSink, progress: Progress?) {
        TODO("Not yet implemented")
    }
}