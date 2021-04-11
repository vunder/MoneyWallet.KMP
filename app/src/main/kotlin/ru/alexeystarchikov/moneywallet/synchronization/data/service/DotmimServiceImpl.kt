package ru.alexeystarchikov.moneywallet.synchronization.data.service

import com.google.gson.GsonBuilder
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import ru.alexeystarchikov.moneywallet.dotmim.sync.serialization.Converter
import ru.alexeystarchikov.moneywallet.dotmim.sync.web.client.*
import ru.alexeystarchikov.moneywallet.synchronization.data.ExcludeStrategy
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.UserDataInformation
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.UserDataRequest
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.DotmimService
import java.util.*

class DotmimServiceImpl : DotmimService {
    private interface DotmimServiceInternal {
        @POST("/sync")
        suspend fun ensureSchema(
                @Header("AuthHeader")
                authHeader: String,

                @Header("dotmim-sync-session-id")
                sessionId: String,

                @Header("dotmim-sync-scope-name")
                scopeName: String,

                @Header("dotmim-sync-step")
                step: Int,

                @Body
                args: HttpMessageEnsureScopesRequest,

                @Header("dotmim-sync-converter")
                converterKey: String? = null
        ): HttpMessageEnsureSchemaResponse

        @POST("/sync")
        suspend fun ensureScope(
                @Header("AuthHeader")
                authHeader: String,

                @Header("dotmim-sync-session-id")
                sessionId: String,

                @Header("dotmim-sync-scope-name")
                scopeName: String,

                @Header("dotmim-sync-step")
                step: Int,

                @Body
                args: HttpMessageEnsureScopesRequest,

                @Header("dotmim-sync-converter")
                converterKey: String? = null
        ): HttpMessageEnsureScopesResponse

        /**
         * Used for both SendChanges and GetChanges
         * @see HttpStep.SendChanges
         * @see HttpStep.GetChanges
         * @see HttpStep.GetSnapshot
         * @see HttpStep.GetEstimatedChangesCount
         */
        @POST("/sync")
        suspend fun changes(
                @Header("AuthHeader")
                authHeader: String,

                @Header("dotmim-sync-session-id")
                sessionId: String,

                @Header("dotmim-sync-scope-name")
                scopeName: String,

                @Header("dotmim-sync-step")
                step: Int,

                @Body
                args: HttpMessageSendChangesRequest,

                @Header("dotmim-sync-converter")
                converterKey: String? = null
        ): HttpMessageSendChangesResponse

        @POST("/sync")
        suspend fun sendMoreChanges(
                @Header("AuthHeader")
                authHeader: String,

                @Header("dotmim-sync-session-id")
                sessionId: String,

                @Header("dotmim-sync-scope-name")
                scopeName: String,

                @Header("dotmim-sync-step")
                step: Int,

                @Body
                args: HttpMessageGetMoreChangesRequest,

                @Header("dotmim-sync-converter")
                converterKey: String? = null
        ): HttpMessageSendChangesResponse

        @POST("/user-data")
        suspend fun getUserData(
                @Header("AuthHeader")
                authHeader: String,

                @Body
                model: UserDataRequest
        ): UserDataInformation
    }

    override val serviceAddress: String
        get() = "http://192.168.0.59:6000"

    private var service: DotmimServiceInternal

    override suspend fun ensureScope(authHeader: String, args: HttpMessageEnsureScopesRequest, converter: Converter?): HttpMessageEnsureScopesResponse {
        return service.ensureScope(authHeader, args.syncContext.sessionId.toString(), args.syncContext.scopeName, HttpStep.EnsureScopes.ordinal, args, converter?.key)
    }

    override suspend fun ensureSchema(authHeader: String, args: HttpMessageEnsureScopesRequest, converter: Converter?): HttpMessageEnsureSchemaResponse {
        return service.ensureSchema(authHeader, args.syncContext.sessionId.toString(), args.syncContext.scopeName, HttpStep.EnsureSchema.ordinal, args, converter?.key)
    }

    override suspend fun getSnapshot(authHeader: String, args: HttpMessageSendChangesRequest, converter: Converter?): HttpMessageSendChangesResponse {
        return service.changes(authHeader, args.syncContext.sessionId.toString(), args.syncContext.scopeName, HttpStep.GetSnapshot.ordinal, args, converter?.key)
    }

    override suspend fun sendChanges(authHeader: String, args: HttpMessageSendChangesRequest, converter: Converter?): HttpMessageSendChangesResponse {
        return service.changes(authHeader, args.syncContext.sessionId.toString(), args.syncContext.scopeName, HttpStep.SendChangesInProgress.ordinal, args, converter?.key)
    }

    override suspend fun moreChanges(authHeader: String, args: HttpMessageGetMoreChangesRequest, converter: Converter?): HttpMessageSendChangesResponse {
        return service.sendMoreChanges(authHeader, args.syncContext.sessionId.toString(), args.syncContext.scopeName, HttpStep.GetMoreChanges.ordinal, args, converter?.key)
    }

    override suspend fun getUserData(authHeader: String, userId: String, scopeId: UUID?): UserDataInformation =
            service.getUserData(authHeader, UserDataRequest(userId, scopeId))

    init {
        val gson = GsonBuilder()
                .setExclusionStrategies(ExcludeStrategy())
                .create()
        val okHttpClient = OkHttpClient.Builder()
                .addInterceptor { chain: Interceptor.Chain ->
                    val buffer = Buffer()
                    chain.request().body?.writeTo(buffer)
                    val bodyHash = buffer.sha256().base64()
                    val authHeader = chain.request().header("AuthHeader") ?: ""
                    val request = chain.request().newBuilder()
                            .removeHeader("AuthHeader")
                            .addHeader("Authorization", authHeader)
                            .addHeader("dotmim-sync-serialization-format", "{\"f\":\"json\"}")
                            .addHeader("dotmim-sync-hash", bodyHash)
                            .build()
                    val response = chain.proceed(request)
                    if (!response.isSuccessful)
                        return@addInterceptor response.newBuilder()
                                .code(200)
                                .body("{ \"succeed\": \"false\", \"statusCode\": \"${response.code}\", \"error\": \"Request error ${response.code}\"}".toResponseBody("application/json".toMediaType()))
                                .build()
                    return@addInterceptor response
                }
                .build()
        val retrofit = Retrofit.Builder()
                .baseUrl(serviceAddress)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
        service = retrofit.create(DotmimServiceInternal::class.java)
    }
}
