package ru.alexeystarchikov.moneywallet.services.notifications.models

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.serialization.kotlinx.bigdecimal.BigDecimalArraySerializer
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.UuidSerializer
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import kotlin.uuid.Uuid

@Serializable
class SplitNotificationModel(
    @Serializable(with = UuidSerializer::class)
    val id: Uuid,
    @Serializable(with = BigDecimalArraySerializer::class)
    val amount: BigDecimal,
    val project: Project? = null,
    val category: Category? = null,
    val memo: String? = null
)
