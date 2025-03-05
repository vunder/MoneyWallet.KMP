package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class PurchaseStore {
    @SerialName("Microsoft")
    Microsoft,

    @SerialName("Google")
    Google,

    @SerialName("Huawei")
    Huawei,

    @SerialName("Developer")
    Developer,

    @SerialName("Gift")
    Gift,

    @SerialName("RuStore")
    RuStore,

    @SerialName("DirectPayment")
    DirectPayment
}
