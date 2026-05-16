package ru.alexeystarchikov.moneywallet.synchronization.data.service

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.appendPathSegments
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.cloud.UnauthorizedException
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.SyncAuthToken
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.SyncNotification
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.UserDataInformation
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.UserDataRequest
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Validity
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.ServerLicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncService
import ru.alexeystarchikov.moneywallet.synchronization.getCauseException
import kotlin.uuid.Uuid

class SyncServiceImpl(
    private val client: HttpClient,
    private val crashLogger: CrashLogger
) : SyncService {
    private val serviceAddress: String = "https://sync-api.money-wallet.net/"
//    private val serviceAddress: String = "http://192.168.0.206:6000/"

    override suspend fun getUserData(authHeader: String, scopeId: Uuid?): UserDataInformation {
        //401 or 403 -> UnauthorizedException
        val response = client.post(serviceAddress) {
            url { appendPathSegments("sync", "user-data-v2") }
            headers.append(HttpHeaders.Authorization, authHeader)
            contentType(ContentType.Application.Json)
            setBody(UserDataRequest(scopeId))
        }

        if (!response.status.isSuccess())
            crashLogger.logError(response, "SyncServiceImpl.getUserData")

        if (response.status.value == 401 || response.status.value == 403)
            throw UnauthorizedException(response.bodyAsText())

        return response.body<UserDataInformation>()
    }

    override suspend fun authenticate(
        inputData: Map<String, String>,
        authWrapper: AuthLayerWrapper,
        notifyCallback: (SyncNotification) -> Unit,
        finishWithError: (source: String, explanation: String) -> Unit,
        finishWithException: (source: String, exception: Throwable) -> Unit,
    ): SyncAuthToken {
        var userId = inputData["USER_ID"] ?: ""
        var authHeader = inputData["AUTH_HEADER"] ?: ""

        if (userId.isBlank() || authHeader.isBlank()) {
            notifyCallback(SyncNotification.SigningIn)
            try {
                if (!authWrapper.initialize()) {
                    val msalChannel = Channel<AuthState>()
                    val signinJob = CoroutineScope(Dispatchers.IO + Job()).launch {
                        authWrapper.currentState.let { state ->
                            if (state.isDeterministic()) {
                                msalChannel.send(state)
                                this.cancel()
                            }
                        }
                        authWrapper.state
                            .filter {
                                it.isDeterministic()
                            }
                            .collect { state ->
                                msalChannel.send(state)
                                this.cancel()
                            }
                    }
                    val timeoutJob = CoroutineScope(Dispatchers.IO + Job()).launch {
                        delay(10_000)
                        signinJob.cancelAndJoin()
                    }
                    val state = msalChannel.receiveCatching()
                    timeoutJob.cancelAndJoin()
                    signinJob.cancelAndJoin()
                    if (!state.isSuccess || state.getOrNull() == AuthState.WaitingToStart || authWrapper.authHeader.isBlank()) {
                        notifyCallback(SyncNotification.NeedToSignInError)
                        finishWithError("auth", "bad auth status")
                        return SyncAuthToken.EMPTY
                    }
                }
                userId = authWrapper.userId
                authHeader = authWrapper.authHeader
            } catch (exception: Throwable) {
                Log.e("sync", "Auth init error", exception)
                if (exception !is CancellationException) {
                    crashLogger.logError(exception, "SynchronizationWorker.signin")
                    notifyCallback(
                        SyncNotification.AuthError(
                            exception.getCauseException().message ?: exception.message
                        )
                    )
                }

                finishWithException("signin", exception)

                return SyncAuthToken.EMPTY
            }
        }

        return SyncAuthToken(userId, authHeader)
    }

    override suspend fun checkLicense(
        token: SyncAuthToken,
        purchaseService: ServerLicenseService,
        notifyCallback: (SyncNotification) -> Unit,
        finishWithError: (source: String, explanation: String) -> Unit,
        finishWithException: (source: String, exception: Throwable) -> Unit,
    ): Boolean {
        notifyCallback(SyncNotification.GettingLicenseInformation)
        try {
            val licenseData = purchaseService.licenseStatus(token.header)
            if (!licenseData.succeed || licenseData.data?.isValid == false) {
                if (licenseData.data == null) {
                    notifyCallback(
                        SyncNotification.LicenseCheckError(
                            token.userId,
                            licenseData.error ?: ""
                        )
                    )
                    finishWithError("license", "license get error")
                } else if (licenseData.succeed && (licenseData.statusCode != "404" && licenseData.statusCode != "NotFound") && licenseData.data.validity < Validity.Valid) {
                    notifyCallback(
                        SyncNotification.LicenseValidityError(
                            token.userId,
                            licenseData.error ?: "",
                            licenseData.data.validity
                        )
                    )
                    finishWithError("license", "license invalid")
                } else {
                    notifyCallback(
                        SyncNotification.LicenseError(
                            token.userId,
                            licenseData.error ?: "",
                            licenseData.statusCode != "404" && licenseData.statusCode != "NotFound"
                        )
                    )
                    finishWithError("license", "license not found")
                }

                return false
            }
        } catch (exception: Throwable) {
            Log.e("sync", "License get error", exception)
            when (exception) {
                is SocketTimeoutException -> notifyCallback(
                    SyncNotification.NetworkError.from(
                        exception
                    )
                )

                is CancellationException -> notifyCallback(SyncNotification.Cancel)
                else -> {
                    if (exception::class.simpleName == "HttpException"
                        && exception.message?.contains("unauth", true) == true
                    )
                        notifyCallback(SyncNotification.NeedToSignInError)
                    else if (exception::class.simpleName != "UnknownHostException") {
                        crashLogger.logError(exception, "SynchronizationWorker.license")
                        notifyCallback(SyncNotification.NetworkError.from(exception))
                    }
                }
            }

            finishWithException("license", exception)

            return false
        }

        return true
    }
}
