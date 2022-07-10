package ru.alexeystarchikov.moneywallet.notifications

import android.util.Log
import com.huawei.hms.push.HmsMessageService
import com.huawei.hms.push.RemoteMessage

class HuaweiMessageService : HmsMessageService() {
    override fun onNewToken(p0: String?) {
        super.onNewToken(p0)

        Log.d(TAG, "onNewToken(_)=$p0")
    }

    override fun onMessageReceived(message: RemoteMessage?) {
        super.onMessageReceived(message)

        message?.let {
            Log.d(TAG, "Message Notification Id: ${it.messageId}")
            Log.d(TAG, "Message Notification data (json): ${it.data}")
            Log.d(TAG, "Message Notification token: ${it.token}")
        }
    }

    companion object {
        private val TAG = HuaweiMessageService::class.java.simpleName
    }
}
