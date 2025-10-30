package ru.alexeystarchikov.moneywallet.cloud

interface CloudStorageFactory {
    suspend fun getStorage(authToken: String): CloudStorageUploader
}
