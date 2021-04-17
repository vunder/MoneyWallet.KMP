package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import ru.alexeystarchikov.moneywallet.dotmim.sync.serialization.Converter
import ru.alexeystarchikov.moneywallet.dotmim.sync.web.client.*
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.UserDataInformation
import java.util.*

interface DotmimService {
    val serviceAddress: String
    suspend fun ensureScope(authHeader: String, args: HttpMessageEnsureScopesRequest, converter: Converter? = null): HttpMessageEnsureScopesResponse
    suspend fun ensureSchema(authHeader: String, args: HttpMessageEnsureScopesRequest, converter: Converter? = null): HttpMessageEnsureSchemaResponse
    suspend fun getSnapshot(authHeader: String, args: HttpMessageSendChangesRequest, converter: Converter? = null): HttpMessageSummaryResponse
    suspend fun sendChanges(authHeader: String, args: HttpMessageSendChangesRequest, converter: Converter? = null): HttpMessageSummaryResponse
    suspend fun moreChanges(authHeader: String, args: HttpMessageGetMoreChangesRequest, converter: Converter? = null): ByteArray
    suspend fun endDownloadChanges(authHeader: String, args: HttpMessageGetMoreChangesRequest, converter: Converter? = null)
    suspend fun getSummary(authHeader: String, args: HttpMessageSendChangesRequest, converter: Converter? = null): HttpMessageSummaryResponse
    suspend fun getUserData(authHeader: String, userId: String, scopeId: UUID?): UserDataInformation
}
