package ru.alexeystarchikov.moneywallet.synchroniation.data.service

import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.data.service.AuthLayerBase

class IOSYALWrapperImpl(
    private val clientId: String,
    private val clientSecret: String,
    scopes: Array<String>,
    private val jwtResult: Boolean = true,
    dataStoreFactory: DataStoreFactory,
    private val client: HttpClient,
    private val json: Json,
    timeService: TimeService
) : AuthLayerBase("SyncYALWrapper", scopes, timeService) {
    override val authHeader: String
        get() = TODO("Not yet implemented")
    override val userId: String
        get() = TODO("Not yet implemented")

    override suspend fun doSignin(canUseInteractiveFlow: Boolean) {
        TODO("Not yet implemented")
    }

    override suspend fun doSignin() {
        TODO("Not yet implemented")
    }

    override fun signOut(): Flow<Boolean> {
        TODO("Not yet implemented")
    }

    override suspend fun getTokenExpiration(): LocalDateTime? {
        TODO("Not yet implemented")
    }

    override suspend fun onTokenExpired() {
        super.onTokenExpired()
    }
}