package ru.alexeystarchikov.moneywallet.application

import kotlinx.io.Sink
import kotlinx.io.Source
import ru.alexeystarchikov.moneywallet.domain.Crypto
import ru.alexeystarchikov.moneywallet.domain.Progress

actual fun getCrypto(): Crypto = IOSCrypto()

class IOSCrypto : Crypto {
    override fun encrypt(text: String): String {
        TODO("Not yet implemented")
    }

    override fun encrypt(inputStream: Source, outputStream: Sink): Boolean {
        TODO("Not yet implemented")
    }

    override fun decrypt(encryptedText: String?): String {
        TODO("Not yet implemented")
    }

    override fun decrypt(inputStream: Source, outputStream: Sink) {
        TODO("Not yet implemented")
    }
}