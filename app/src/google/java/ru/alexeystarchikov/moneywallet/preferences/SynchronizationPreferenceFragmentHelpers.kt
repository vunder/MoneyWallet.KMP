package ru.alexeystarchikov.moneywallet.preferences

import android.content.Context
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.GooglePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService

suspend fun purchaseProVersion(
    context: Context,
    licenseService: LicenseService,
    purchaseService: PurchaseService,
    authWrapper: AuthLayerWrapper
) {
    licenseService.getGooglePurchase(
        context,
        PreferencesHelper.PRO_VERSION
    )?.let { purchase ->
        purchaseService.googlePurchase(
            authWrapper.authHeader,
            GooglePurchaseModel(
                orderId = purchase.orderId,
                isAutoRenewal = purchase.isAutoRenewal,
                purchaseToken = purchase.purchaseToken,
                signature = purchase.signature,
                sku = purchase.sku,
                purchaseTime = purchase.purchaseTime,
                originJson = purchase.originJson,
                purchaseState = purchase.purchaseState,
                developerPayload = purchase.developerPayload,
                isFree = true
            )
        )
    }
}
