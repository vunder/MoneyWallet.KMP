package ru.alexeystarchikov.moneywallet.preferences

import android.content.Context
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.AmazonPurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService

suspend fun purchaseProVersion(
    context: Context,
    licenseService: LicenseService,
    purchaseService: PurchaseService,
    msalWrapper: MSALWrapper
) {
    licenseService.getAmazonPurchase(
        context,
        PreferencesHelper.PRO_VERSION_HMS
    )?.let { purchase ->
        purchaseService.amazonPurchase(
            msalWrapper.authHeader,
            AmazonPurchaseModel(
                orderId = purchase.orderId,
                isFree = true
            )
        )
    }
}
