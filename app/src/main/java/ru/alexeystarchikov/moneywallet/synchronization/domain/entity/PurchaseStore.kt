package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.synchronization.data.EnumByNameSerializer

class PurchaseStoreSerializer : EnumByNameSerializer<PurchaseStore>()

@Serializable(with = PurchaseStoreSerializer::class)
enum class PurchaseStore {
    Microsoft,

    Google,

    Huawei,

    Developer,

    Gift
}
