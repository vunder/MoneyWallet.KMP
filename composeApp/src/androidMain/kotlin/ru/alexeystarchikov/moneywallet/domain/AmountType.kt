package ru.alexeystarchikov.moneywallet.domain

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.BigDecimalSerializer
import java.math.BigDecimal

@Serializable
sealed interface Amount {
    val text: String
    val value: BigDecimal

    @Serializable
    data class IncomeAmount(
        override val text: String,

        @Serializable(with = BigDecimalSerializer::class)
        override val value: BigDecimal
    ) : Amount

    @Serializable
    data class ExpenseAmount(
        override val text: String,

        @Serializable(with = BigDecimalSerializer::class)
        override val value: BigDecimal
    ) : Amount

    @Serializable
    data class TransferAmount(
        override val text: String,

        @Serializable(with = BigDecimalSerializer::class)
        override val value: BigDecimal,
        val isIncome: Boolean
    ) : Amount

    data object Unknown : Amount {
        override val text = "<none>"
        override val value: BigDecimal = BigDecimal.ZERO
    }
}
