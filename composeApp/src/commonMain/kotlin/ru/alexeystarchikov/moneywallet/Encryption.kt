package ru.alexeystarchikov.moneywallet

import kotlinx.io.RawSink
import kotlinx.io.RawSource

fun String.encrypt(): String = Encryption.encrypt(this)
fun String.decrypt(): String = Encryption.decrypt(this)

interface IEncryption {
    fun encrypt(text: String): String
    fun encrypt(inputStream: RawSource, outputStream: RawSink): Boolean
    fun decrypt(encryptedText: String?): String
}

interface Progress {
    fun onProgress(progress: Float)
}

expect object Encryption : IEncryption {
}
