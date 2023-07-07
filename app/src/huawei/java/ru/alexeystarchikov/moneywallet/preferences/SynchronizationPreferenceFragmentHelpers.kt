package ru.alexeystarchikov.moneywallet.preferences

import android.content.Context
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.HuaweiPurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService

suspend fun purchaseProVersion(
    context: Context,
    licenseService: LicenseService,
    purchaseService: PurchaseService,
    authWrapper: AuthLayerWrapper
) {
    licenseService.getHuaweiPurchase(
        context,
        PreferencesHelper.PRO_VERSION_HMS
    )?.let { purchase ->
        purchaseService.huaweiPurchase(
            authWrapper.authHeader,
            HuaweiPurchaseModel(
                purchaseData = purchase.first,
                dataSignature = purchase.second,
                isFree = true
            )
        )
    }
}
