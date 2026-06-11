package ru.alexeystarchikov.moneywallet.synchronization.data.service

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.GooglePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.GooglePurchaseResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.HuaweiPurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.HuaweiPurchaseResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.PurchaseResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.PurchaseStore
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.RuStorePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.RuStorePurchaseResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Subscription
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.ServerLicenseService

class ServerLicenseServiceImpl(
    private val client: HttpClient,
    private val crashLogger: CrashLogger
) : ServerLicenseService {
    override suspend fun purchase(
        authHeader: String,
        model: Subscription
    ): DataResponse<PurchaseResponse> {
//        GlobalBus.post(ShowSnackbarMessageEvent("Purchase is not available yet"))
//        return DataResponse(false, "", "not implemented", null)

        Log.d(TAG, model.toString())
        val url = when (model.store) {
            PurchaseStore.Google -> GOOGLE
            PurchaseStore.Huawei -> HUAWEI
            PurchaseStore.RuStore -> RUSTORE
            else -> throw Exception("Do not know how to process ${model.store}")
        }
        return client.post(url) {
            headers.append(HttpHeaders.Authorization, authHeader)
            contentType(ContentType.Application.Json)
            setBody(model)
        }.body<DataResponse<PurchaseResponse>>()
    }

    override suspend fun huaweiPurchase(
        authHeader: String,
        model: HuaweiPurchaseModel
    ): DataResponse<HuaweiPurchaseResponse> {
        Log.d(TAG, model.toString())
        return client.post(HUAWEI) {
            headers.append(HttpHeaders.Authorization, authHeader)
            contentType(ContentType.Application.Json)
            setBody(model)
        }.body<DataResponse<HuaweiPurchaseResponse>>()
    }

    override suspend fun googlePurchase(
        authHeader: String,
        model: GooglePurchaseModel
    ): DataResponse<GooglePurchaseResponse> {
        Log.d(TAG, model.toString())
        return client.post(GOOGLE) {
            headers.append(HttpHeaders.Authorization, authHeader)
            contentType(ContentType.Application.Json)
            setBody(model)
        }.body<DataResponse<GooglePurchaseResponse>>()
    }

    override suspend fun rustorePurchase(
        authHeader: String,
        model: RuStorePurchaseModel
    ): DataResponse<RuStorePurchaseResponse> {
        Log.d(TAG, model.toString())
        return client.post(RUSTORE) {
            headers.append(HttpHeaders.Authorization, authHeader)
            contentType(ContentType.Application.Json)
            setBody(model)
        }.body<DataResponse<RuStorePurchaseResponse>>()
    }

    override suspend fun licenseStatus(authHeader: String): DataResponse<LicenseStatusResponse> =
        try {
            client.get(LICENSE_STATUS) {
                headers.append(HttpHeaders.Authorization, authHeader)
            }.body<DataResponse<LicenseStatusResponse>>()
        } catch (ex: Throwable) {
            if (!ex.cause.toString()
                    .contains("java.net.ConnectException") && ex !is io.ktor.client.network.sockets.SocketTimeoutException
            )
                crashLogger.logError(ex, "PurchaseServiceImpl.licenseStatus")
            DataResponse(false, "500", ex.message ?: "error", null)
        }

    companion object {
        private val TAG = ServerLicenseServiceImpl::class.simpleName ?: ""
        private const val BASE_URL = "https://purchase-api.money-wallet.net/"

        //        private const val BASE_URL = "http://10.0.2.2:7000/"
        private const val HUAWEI = "${BASE_URL}purchase/huawei"
        private const val GOOGLE = "${BASE_URL}purchase/google"
        private const val RUSTORE = "${BASE_URL}purchase/rustore"
        private const val LICENSE_STATUS = "${BASE_URL}purchase/license-status"
    }
}
