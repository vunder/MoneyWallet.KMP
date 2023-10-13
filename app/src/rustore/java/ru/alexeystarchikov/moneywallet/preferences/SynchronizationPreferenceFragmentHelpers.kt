package ru.alexeystarchikov.moneywallet.preferences

import android.content.Context
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.RuStorePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService

suspend fun purchaseProVersion(
    context: Context,
    licenseService: LicenseService,
    purchaseService: PurchaseService,
    authWrapper: AuthLayerWrapper
) {
    licenseService.getRuStorePurchase(
        context,
        PreferencesHelper.PRO_VERSION
    )?.let { purchase ->
        purchaseService.rustorePurchase(
            authWrapper.authHeader,
            RuStorePurchaseModel(
                purchaseId = purchase.purchaseId,
                purchaseTime = purchase.purchaseTime,
                orderId = purchase.orderId,
                amount = purchase.amount,
                currency = purchase.currency,
                quantity = purchase.quantity,
                developerPayload = purchase.developerPayload,
                isFree = true,
                invoiceToken = purchase.invoiceToken,
                subscriptionToken = purchase.subscriptionToken
            )
        )
    }
}
