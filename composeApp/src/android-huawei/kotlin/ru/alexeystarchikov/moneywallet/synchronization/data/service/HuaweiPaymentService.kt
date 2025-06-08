package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.content.Context
import android.util.Log
import com.huawei.hms.iap.Iap
import com.huawei.hms.iap.IapClient
import com.huawei.hms.iap.entity.InAppPurchaseData
import com.huawei.hms.iap.entity.OwnedPurchasesReq
import com.huawei.hms.iap.entity.OwnedPurchasesResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.fillOSProperties
import ru.alexeystarchikov.moneywallet.synchronization.domain.SyncInfo
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.PurchaseStore
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Subscription
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PaymentService

class HuaweiPaymentService(
    private val context: Context
) : PaymentService {
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    override suspend fun getExistingPurchase(): Subscription? {
        val huaweiPurchaseChannel = createHuaweiBilling()
        val purchase = huaweiPurchaseChannel.receive()
        huaweiPurchaseChannel.close()

        return purchase
    }

    private fun createHuaweiBilling(): Channel<Subscription?> {
        val channel = Channel<Subscription?>()
        Iap.getIapClient(context)
            .isEnvReady
            .addOnSuccessListener {
                val req = OwnedPurchasesReq().apply {
                    priceType = IapClient.PriceType.IN_APP_SUBSCRIPTION
                }
                Iap.getIapClient(context).obtainOwnedPurchases(req)
                    .addOnSuccessListener { pr: OwnedPurchasesResult ->
                        if (pr.status.isSuccess && pr.itemList.contains(SyncInfo.HUAWEI_SUBSCRIPTION_ID)) {
                            val index = pr.itemList.indexOf(SyncInfo.HUAWEI_SUBSCRIPTION_ID)
                            val iapData = InAppPurchaseData(pr.inAppPurchaseDataList[index])
                            scope.launch {
                                if (iapData.purchaseState == InAppPurchaseData.PurchaseState.PURCHASED)
                                    channel.send(
                                        iapData.toHuaweiPurchaseModel(
                                            pr.inAppPurchaseDataList[index],
                                            pr.inAppSignature[index]
                                        )
//                                        Triple(
//                                            pr.inAppPurchaseDataList[index],
//                                            pr.inAppSignature[index],
//                                            iapData.price == 0L// || iapData.productId == PreferencesHelper.PRO_VERSION_HMS
//                                        )
                                    )
                                else
                                    channel.send(null)
                            }
                        }
                    }
                    .addOnFailureListener {
                        error("Error getting current purchases")
                        val properties =
                            hashMapOf<String, String>().apply { fillOSProperties(context) }
                        CrashesHelper.logError(
                            it,
                            "LicenseServiceImpl.getIapClient.obtainOwnedPurchases",
                            properties
                        )
                        scope.launch {
                            channel.send(null)
                        }
                    }
            }
            .addOnFailureListener { e ->
                error("Cannot access AppGallery (${e.message})")
                val properties = hashMapOf<String, String>().apply { fillOSProperties(context) }
                CrashesHelper.logError(e, "LicenseServiceImpl.getIapClient.isEnvReady", properties)
                scope.launch {
                    channel.send(null)
                }
            }

        return channel
    }

    private fun error(message: String) {
        Log.e(TAG, message)
        GlobalBus.post(ShowSnackbarMessageEvent(message))
    }

    private fun InAppPurchaseData.toHuaweiPurchaseModel(json: String, signature: String) =
        Subscription(
            store = PurchaseStore.Huawei,
            id = this.orderID!!,
            isAutoRenewing = this.isAutoRenewing,
            token = this.purchaseToken,
            signature = signature,
            sku = this.productName,
            purchaseTime = this.purchaseTime,
            originalJson = json,
            payload = this.developerPayload
        )

    companion object {
        private val TAG = HuaweiPaymentService::class.java.simpleName
    }
}
