package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.serialization.kotlinx.bigdecimal.BigDecimalArraySerializer
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.UuidSerializer
import kotlin.uuid.Uuid

@Serializable
sealed interface TransactionEditRoutes {
    @Serializable
    data class CurrencyTransfer(
        val data: DataType
    ) : TransactionEditRoutes {
        @Serializable
        data class DataType(
            @Serializable(with = UuidSerializer::class)
            val sourceAccountId: Uuid,
            @Serializable(with = BigDecimalArraySerializer::class)
            val amount: BigDecimal,
            @Serializable(with = UuidSerializer::class)
            val destAccountId: Uuid,
            @Serializable(with = BigDecimalArraySerializer::class)
            val result: BigDecimal? = null
        )
    }

    @Serializable
    data object TransactionImages : TransactionEditRoutes

    @Serializable
    data class TransactionLocation(
        val latitude: Double? = null,
        val longitude: Double? = null,
        val isTemporary: Boolean = true
    ) : TransactionEditRoutes
}
