package ru.alexeystarchikov.moneywallet.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.serialization.kotlinx.bigdecimal.BigDecimalArraySerializer
import kotlinx.serialization.Serializable

@Serializable
sealed interface Amount {
    val text: String

    @Serializable(with = BigDecimalArraySerializer::class)
    val value: BigDecimal

    @Serializable
    data class IncomeAmount(
        override val text: String,

        @Serializable(with = BigDecimalArraySerializer::class)
        override val value: BigDecimal
    ) : Amount

    @Serializable
    data class ExpenseAmount(
        override val text: String,

        @Serializable(with = BigDecimalArraySerializer::class)
        override val value: BigDecimal
    ) : Amount

    @Serializable
    data class TransferAmount(
        override val text: String,

        @Serializable(with = BigDecimalArraySerializer::class)
        override val value: BigDecimal,
        val isIncome: Boolean
    ) : Amount

    @Serializable
    data object Unknown : Amount {
        override val text = "<none>"
        override val value: BigDecimal = BigDecimal.ZERO
    }
}
