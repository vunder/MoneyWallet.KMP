package ru.alexeystarchikov.moneywallet.cloud

import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.cloud.onedrive.OneDriveApiWrapper
import ru.alexeystarchikov.moneywallet.cloud.yandex.YandexDiskApiWrapper
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor

class CloudStorageFactoryImpl(
    private val preferenceAccessor: DatabasePreferenceAccessor,
    private val client: HttpClient,
    private val json: Json,
    private val crashLogger: CrashLogger
) : CloudStorageFactory {
    override suspend fun getStorage(authToken: String): CloudStorageUploader =
        if (preferenceAccessor.autoBackupAuthProviderFlow.first() == CloudStorageAuthProvider.Microsoft)
            OneDriveApiWrapper(authToken, client, json, crashLogger)
        else
            YandexDiskApiWrapper(authToken, client, crashLogger)
}
