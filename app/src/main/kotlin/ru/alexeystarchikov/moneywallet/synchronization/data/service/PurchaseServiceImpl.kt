package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.util.Log
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService

class PurchaseServiceImpl : PurchaseService {
    override fun huaweiPurchase(token: String, purchaseData: String, purchaseSignature: String, isFree: Boolean) {
        val payload = "{\"purchaseData\": \"$purchaseData\", \"dataSignature\": \"$purchaseSignature\", \"isFree\": \"${if (isFree) "true" else "false"}\"}"
        Log.d("PurchaseServiceImpl", payload)
    }

    override fun licenseStatus() {
    }
}
