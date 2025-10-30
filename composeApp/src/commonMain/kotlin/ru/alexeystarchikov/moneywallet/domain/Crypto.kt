package ru.alexeystarchikov.moneywallet.domain

import kotlinx.io.Sink
import kotlinx.io.Source

interface Progress {
    fun onProgress(progress: Float)
}

interface Crypto {
    fun encrypt(text: String): String
    fun encrypt(inputStream: Source, outputStream: Sink): Boolean
    fun decrypt(encryptedText: String?): String
    fun decrypt(inputStream: Source, outputStream: Sink)
}