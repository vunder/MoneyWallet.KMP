package ru.alexeystarchikov.moneywallet.synchronization.data.service

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.appendPathSegments
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import ru.alexeystarchikov.moneywallet.cloud.UnauthorizedException
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.UserDataInformation
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.UserDataRequest
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncService
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class SyncServiceImpl(private val client: HttpClient) : SyncService {
    private val serviceAddress: String = "https://sync-api.money-wallet.net/"
//    private val serviceAddress: String = "http://192.168.0.206:6000/"

    override suspend fun getUserData(authHeader: String, scopeId: Uuid?): UserDataInformation {
        //401 or 403 -> UnauthorizedException
        val response = client.post(serviceAddress) {
            url { appendPathSegments("sync", "user-data") }
            headers.append(HttpHeaders.Authorization, authHeader)
            contentType(ContentType.Application.Json)
            setBody(UserDataRequest(scopeId))
        }

        if (!response.status.isSuccess())
            CrashesHelper.logError(response, "SyncServiceImpl.getUserData")

        if (response.status.value == 401 || response.status.value == 403)
            throw UnauthorizedException(response.bodyAsText())

        return response.body<UserDataInformation>()
    }
}
