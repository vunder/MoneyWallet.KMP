package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import com.google.gson.annotations.JsonAdapter
import ru.alexeystarchikov.moneywallet.synchronization.data.service.EnumByNameAdapter

@JsonAdapter(EnumByNameAdapter::class)
enum class PurchaseStore {
    Microsoft,

    Google,

    Huawei,

    Developer,

    Gift
}
