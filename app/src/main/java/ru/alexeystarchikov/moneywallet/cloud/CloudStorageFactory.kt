package ru.alexeystarchikov.moneywallet.cloud

interface CloudStorageFactory {
    fun getStorage(): CloudStorageUploader
}
