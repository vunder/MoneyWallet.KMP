package ru.alexeystarchikov.moneywallet.notifications

import com.microsoft.windowsazure.messaging.notificationhubs.NotificationHub
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.dagger.App

fun App.initNotifications() {
    NotificationHub.setListener(CustomNotificationListener())
    NotificationHub.start(this, BuildConfig.AzureHubName, BuildConfig.AzureHubConnectionString)
}
