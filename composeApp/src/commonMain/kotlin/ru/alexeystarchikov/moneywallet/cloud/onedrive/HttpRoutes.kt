package ru.alexeystarchikov.moneywallet.cloud.onedrive

object HttpRoutes {
    private const val BASE_URL = "https://graph.microsoft.com/v1.0/"

    const val DRIVE = "${BASE_URL}drive/"
    const val ME_DRIVE_ROOT = "${BASE_URL}me/drive/root:/"
}