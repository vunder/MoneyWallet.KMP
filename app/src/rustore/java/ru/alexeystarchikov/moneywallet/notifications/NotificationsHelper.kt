package ru.alexeystarchikov.moneywallet.notifications

import ru.alexeystarchikov.moneywallet.dagger.App
import ru.rustore.sdk.pushclient.RuStorePushClient
import ru.rustore.sdk.pushclient.common.logger.DefaultLogger

fun App.initNotifications() {
    RuStorePushClient.init(
        application = this,
        projectId = "pcb3dmMrL1ygHhH3jMXSB4aEDFZgqYCf",
        logger = DefaultLogger()
    )
}
