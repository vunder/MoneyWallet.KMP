package ru.alexeystarchikov.moneywallet

import ru.alexeystarchikov.moneywallet.domain.ToastMessageEvent

expect open class ToastManager() {
    fun showToast(message: String, toastDurationType: ToastMessageEvent.ToastDurationType)
}