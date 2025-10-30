package ru.alexeystarchikov.moneywallet.dao

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum

sealed class TransactionFilter {
    data class DateFilter(val value: LocalDateTime) : TransactionFilter()
    data class AmountFilter(val valueFrom: BigDecimal, val valueTo: BigDecimal) :
        TransactionFilter()

    data class TextFilter(val value: String) : TransactionFilter()
    data class TransactionTypeFilter(val value: TransactionFilterModeEnum) : TransactionFilter()
    data class DateRangeFilter(val start: LocalDateTime, val end: LocalDateTime) :
        TransactionFilter()

    data object IncomesFilter : TransactionFilter()
    data object ExpensesFilter : TransactionFilter()
}