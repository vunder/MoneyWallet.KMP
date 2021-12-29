package ru.alexeystarchikov.moneywallet.preferences

import android.content.Context
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.HuaweiPurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService

suspend fun purchaseProVersion(
    context: Context,
    licenseService: LicenseService,
    purchaseService: PurchaseService,
    msalWrapper: MSALWrapper
) {
    licenseService.getGooglePurchase(
        context,
        PreferencesHelper.PRO_VERSION
    )?.let { purchase ->
        purchaseService.googlePurchase(
            msalWrapper.authHeader,
            GooglePurchaseModel(
                purchaseData = purchase.first,
                dataSignature = purchase.second,
                isFree = true
            )
        )
    }
}
