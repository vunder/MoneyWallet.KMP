package ru.alexeystarchikov.moneywallet.cloud.yandex

object HttpRoutes {
    private const val BASE_URL = "https://cloud-api.yandex.net/v1/"

    const val DISK = "${BASE_URL}disk/"
    const val RESOURCES = "${BASE_URL}disk/resources/"
    const val UPLOAD = "${BASE_URL}disk/resources/upload"
}