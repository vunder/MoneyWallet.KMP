package ru.alexeystarchikov.moneywallet.notifications

import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.rustore.sdk.billingclient.utils.resolveForBilling
import ru.rustore.sdk.core.exception.RuStoreException
import ru.rustore.sdk.pushclient.RuStorePushClient
import ru.rustore.sdk.pushclient.common.logger.DefaultLogger

fun App.initNotifications() {
    try {
        RuStorePushClient.init(
            application = this,
            projectId = "pcb3dmMrL1ygHhH3jMXSB4aEDFZgqYCf",
            logger = DefaultLogger()
        )
    } catch (e: Throwable) {
        CrashesHelper.logError(e, "RuStore initNotifications")
        if (e is RuStoreException)
            e.resolveForBilling(applicationContext)
    }
}
