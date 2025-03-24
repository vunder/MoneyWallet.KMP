package ru.alexeystarchikov.moneywallet.domain

import kotlinx.io.RawSink
import kotlinx.io.RawSource

interface Progress {
    fun onProgress(progress: Float)
}

interface Crypto {
    fun encrypt(text: String): String
    fun encrypt(inputStream: RawSource, outputStream: RawSink): Boolean
    fun decrypt(encryptedText: String?): String
    fun decrypt(inputStream: RawSource, outputStream: RawSink, progress: Progress?)
}