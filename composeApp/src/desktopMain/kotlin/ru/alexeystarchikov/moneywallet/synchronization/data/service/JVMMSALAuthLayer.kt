package ru.alexeystarchikov.moneywallet.synchronization.data.service

import com.microsoft.aad.msal4j.IAuthenticationResult
import com.microsoft.aad.msal4j.InteractiveRequestParameters
import com.microsoft.aad.msal4j.MsalException
import com.microsoft.aad.msal4j.PublicClientApplication
import com.microsoft.aad.msal4j.SilentParameters
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthenticationProvider
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncAuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SynchronizationAuthenticationProvider
import java.net.URI
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Instant

class JVMMSALAuthLayer(
    name: String,
    scopes: Array<String>,
    timeService: TimeService,
    dataStoreFactory: DataStoreFactory,
    private val crashLogger: CrashLogger
) : AuthLayerBase(name, scopes, timeService), SynchronizationAuthenticationProvider,
    CloudStorageAuthenticationProvider {
    private val tenant = "common"//"7c04df0e-c4b8-4960-a04f-18bdddabbc4b"
    private val authority = "https://login.microsoftonline.com/$tenant"
    private var msalApp: PublicClientApplication? = null
    private var authenticationResult: IAuthenticationResult? = null
    private val dataStore = dataStoreFactory.create("jvm_msal_$name")

    override val syncProvider: SyncAuthProvider
        get() = SyncAuthProvider.Microsoft

    override val storageProvider: CloudStorageAuthProvider
        get() = CloudStorageAuthProvider.Microsoft

    override val authHeader: String
        get() = authenticationResult?.accessToken()?.let { "Bearer $it" } ?: ""

    override val userId: String
        get() = authenticationResult?.getUserId()?.trim('"') ?: ""// Not Signed-In

    override suspend fun doSignin(canUseInteractiveFlow: Boolean) {
        updateState(AuthState.GettingApp)
        msalApp = PublicClientApplication.builder(BuildKonfig.MSAL_CLIENT_ID)
            .authority(authority)
            .setTokenCacheAccessAspect(TokenPersistence(dataStore))
            .build()
        commitState(AuthState.GotApp)
        updateState(AuthState.GettingAccount)
        val accounts = msalApp?.accounts?.join()
        val account = accounts?.firstOrNull()
        commitState(AuthState.GotAccount)

        if (account == null && !canUseInteractiveFlow) {
            updateState(AuthState.NeedToSignIn)
        } else if (account == null) {
            updateState(AuthState.SigningIn)
            try {
                val parameters = InteractiveRequestParameters
                    .builder(URI("http://localhost"))
                    .scopes(scopes.toSet())
                    .build()

                // Try to acquire a token interactively with the system browser. If successful, you should see
                // the token and account information printed out to the console
                authenticationResult = msalApp?.acquireToken(parameters)?.join()
                if (authenticationResult != null)
                    commitState(AuthState.SignedIn)
                else
                    resetState()
            } catch (ex: Throwable) {
                crashLogger.logError(ex, "JVMMSALAuthLayer.doSignin->Interactive")
                resetState()
            }
        } else {
            updateState(AuthState.GettingTokenSilently)

            try {
                val silentParameters =
                    SilentParameters
                        .builder(scopes.toSet(), account)
                        .build()

                // try to acquire the token silently. This call will fail because the token cache
                // does not have any data for the user you're trying to acquire a token for
                authenticationResult = msalApp?.acquireTokenSilently(silentParameters)?.join()
                if (authenticationResult != null)
                    commitState(AuthState.SignedIn)
                else
                    resetState()
            } catch (ex: Exception) {
                val exceptionCause = ex.cause
                if (exceptionCause is MsalException) {
                    exceptionCause.log("JVMMSALAuthLayer.doSignin->Silent")
                    val parameters = InteractiveRequestParameters
                        .builder(URI("http://localhost"))
                        .scopes(scopes.toSet())
                        .build()

                    // Try to acquire a token interactively with the system browser. If successful, you should see
                    // the token and account information printed out to the console
                    authenticationResult = msalApp?.acquireToken(parameters)?.join()
                    if (authenticationResult != null)
                        commitState(AuthState.SignedIn)
                    else
                        resetState()
                } else {
                    crashLogger.logError(
                        ex,
                        "JVMMSALAuthLayer.doSignin->Silent(not MsalException)"
                    )
                    // Handle other exceptions accordingly
                    resetState()
                }
            }
        }
    }

    override suspend fun doSignin() {
        doSignin(false)
    }

    override fun signOut(): Flow<Boolean> {
        if (msalApp == null)
            return flowOf(false)

        updateState(AuthState.SigningOut)
        val channel = Channel<Boolean>()
        msalApp?.removeAccount(authenticationResult?.account())?.join()
        commitState(AuthState.SignedOut)
        return channel.consumeAsFlow()
    }

    override suspend fun getTokenExpiration(): LocalDateTime? =
        authenticationResult?.expiresOnDate()?.time?.let { time ->
            Instant.fromEpochMilliseconds(time).toLocalDateTime(TimeZone.currentSystemDefault())
        }

    override suspend fun onTokenExpired() {
        authenticationResult = null
    }

    private fun MsalException.log(source: String) {
        val properties = hashMapOf<String, String>(
            "ComponentName" to name,
            "source" to source,
            "exceptionClassName" to (this::class.simpleName ?: ""),
            "errorCode" to this.errorCode(),
            "msg" to (this.message ?: ""),
        )
        if (this is com.microsoft.aad.msal4j.MsalServiceException) {
            properties["correlationId"] = this.correlationId()
            properties["managedIdentitySource"] = this.managedIdentitySource()
            properties["statusMessage"] = this.statusMessage()
            properties["claims"] = this.claims()
        }
        if (this is com.microsoft.aad.msal4j.MsalInteractionRequiredException) {
            properties["reason"] = this.reason().name
        }
        crashLogger.logError(this, properties)
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun IAuthenticationResult.getUserId(): String {
        val parts = this.idToken().split('.')
        val payloadToDecode = parts[1].trim()
        val decodedBytes =
            Base64.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(payloadToDecode)
        val payload = decodedBytes.decodeToString()
        val jsonObject = Json.decodeFromString<JsonObject>(payload)
        return jsonObject["sub"].toString()
    }
}
