package ru.alexeystarchikov.moneywallet.domain

interface SubscriptionHelper {
    fun isAvailable(): Boolean
    fun setShowProgressHandler(handler: ((String) -> Unit)?)
    fun setHideProgressHandler(handler: (() -> Unit)?)
    fun setErrorHandler(handler: (() -> Unit)?)
    fun launchBilling(onError: (String) -> Unit)
}
