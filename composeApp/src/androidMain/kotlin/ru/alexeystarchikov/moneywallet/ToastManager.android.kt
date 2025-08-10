package ru.alexeystarchikov.moneywallet

import android.app.Activity
import android.widget.Toast
import ru.alexeystarchikov.moneywallet.domain.ToastMessageEvent

actual open class ToastManager actual constructor() {
    actual fun showToast(message: String, toastDurationType: ToastMessageEvent.ToastDurationType) {
        val context = activityProvider.invoke()
        val duration = when (toastDurationType) {
            ToastMessageEvent.ToastDurationType.SHORT -> Toast.LENGTH_SHORT
            ToastMessageEvent.ToastDurationType.LONG -> Toast.LENGTH_LONG
        }
        Toast.makeText(context, message, duration).show()
    }
}

private var activityProvider: () -> Activity? = {
    null
}

fun setActivityProvider(provider: () -> Activity?) {
    activityProvider = provider
}