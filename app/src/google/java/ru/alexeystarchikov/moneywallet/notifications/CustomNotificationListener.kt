package ru.alexeystarchikov.moneywallet.notifications

import android.content.Context
import android.util.Log
import com.google.firebase.messaging.RemoteMessage
import com.microsoft.windowsazure.messaging.notificationhubs.NotificationListener


class CustomNotificationListener : NotificationListener {
    private val TAG = CustomNotificationListener::class.java.simpleName

    override fun onPushNotificationReceived(context: Context?, message: RemoteMessage?) {
        /* The following notification properties are available. */
        /* The following notification properties are available. */
        val notification = message?.notification
        val title = notification?.title
        val body = notification?.body
        val data = message?.data

        if (message != null) {
            Log.d(TAG, "Message Notification Title: $title")
            Log.d(TAG, "Message Notification Body: $body")
        }

        if (data != null) {
            for ((key, value) in data) {
                Log.d(TAG, "key, $key value $value")
            }
        }
    }
}
