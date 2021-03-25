package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import ru.alexeystarchikov.moneywallet.dotmim.sync.serialization.Converter
import ru.alexeystarchikov.moneywallet.dotmim.sync.web.client.*

interface DotmimService {
    suspend fun ensureScope(args: HttpMessageEnsureScopesRequest, converter: Converter? = null): HttpMessageEnsureSchemaResponse
    suspend fun changes(args: HttpMessageSendChangesRequest, converter: Converter? = null): HttpMessageSendChangesResponse
    suspend fun moreChanges(args: HttpMessageGetMoreChangesRequest, converter: Converter? = null): HttpMessageSendChangesResponse
}
