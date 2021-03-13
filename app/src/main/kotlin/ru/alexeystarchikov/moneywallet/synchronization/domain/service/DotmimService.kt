package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import ru.alexeystarchikov.moneywallet.dotmim.sync.web.client.HttpMessageEnsureSchemaResponse
import ru.alexeystarchikov.moneywallet.dotmim.sync.web.client.HttpMessageEnsureScopesRequest

interface DotmimService {
    suspend fun ensureScope(args: HttpMessageEnsureScopesRequest): HttpMessageEnsureSchemaResponse
}
