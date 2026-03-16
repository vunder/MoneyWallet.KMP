package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.zero

/**
 * Splits sum amount
 */
sealed class SplitSumAmount(val amount: String) {
    /**
     * Split sum equals to the transaction's amount
     */
    class Normal(value: String) : SplitSumAmount(value)

    /**
     * Split sum exceeds the transaction's amount
     */
    class Exceed(value: String, val extra: String, val extraValue: BigDecimal = BigDecimal.zero()) :
        SplitSumAmount(value)

    /**
     * Split sum is less that the transaction's amount
     */
    class NotAssigned(
        value: String,
        val extra: String,
        val extraValue: BigDecimal = BigDecimal.zero()
    ) : SplitSumAmount(value)
}
