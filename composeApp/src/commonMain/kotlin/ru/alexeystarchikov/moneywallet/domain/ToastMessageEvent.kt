package ru.alexeystarchikov.moneywallet.domain

data class ToastMessageEvent(
    val message: String,
    val toastDurationType: ToastDurationType
) {
    enum class ToastDurationType {
        SHORT,
        LONG
    }
}