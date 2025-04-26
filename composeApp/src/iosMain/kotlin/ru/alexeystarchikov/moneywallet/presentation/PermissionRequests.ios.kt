package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionCarPlay
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNUserNotificationCenter

@Composable
actual fun RequestNotificationsPermissions() {
    LaunchedEffect(Unit) {
        UNUserNotificationCenter.currentNotificationCenter()
            .getNotificationSettingsWithCompletionHandler { status ->
                val statusResult = status?.authorizationStatus ?: UNAuthorizationStatusNotDetermined
                if (statusResult == UNAuthorizationStatusNotDetermined) {
                    UNUserNotificationCenter.currentNotificationCenter()
                        .requestAuthorizationWithOptions(
                            UNAuthorizationOptionSound
                                .or(UNAuthorizationOptionAlert)
                                .or(UNAuthorizationOptionBadge)
                                .or(UNAuthorizationOptionCarPlay)
                        ) { _, _ -> }
                }
            }
    }
}