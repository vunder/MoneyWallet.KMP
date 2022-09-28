package ru.alexeystarchikov.moneywallet.preferences

import android.content.Context
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.AmazonPurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.RuStorePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService

suspend fun purchaseProVersion(
    context: Context,
    licenseService: LicenseService,
    purchaseService: PurchaseService,
    msalWrapper: MSALWrapper
) {
    licenseService.getRuStorePurchase(
        context,
        PreferencesHelper.PRO_VERSION
    )?.let { purchase ->
        purchaseService.rustorePurchase(
            msalWrapper.authHeader,
            RuStorePurchaseModel(
                purchaseId = purchase.purchaseId,
                orderId = purchase.orderId,
                isFree = true
            )
        )
    }
}
