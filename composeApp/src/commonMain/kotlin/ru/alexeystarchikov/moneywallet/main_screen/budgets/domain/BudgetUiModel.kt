package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.BudgetType
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.uuid.Uuid

@Immutable
data class BudgetUiModel(
    val id: Uuid,
    val period: String,
    val name: String,
    /** Negative for a spending budget, positive for an income one */
    val limit: BigDecimal,
    /** Signed sum of the budget transactions: spending is negative */
    val balance: BigDecimal,
    /** Used share of the limit, 1 = 100% */
    val percent: Float = usedShare(limit, balance),
    val isUpcoming: Boolean = false,
    val isCompleted: Boolean = false,
    /** End of the budget period (exclusive), used to sort completed budgets */
    val periodEnd: LocalDateTime? = null,
    /** Start of the budget period (inclusive) */
    val periodStart: LocalDateTime? = null,
    val type: BudgetType = BudgetType.Monthly
) {
    /** Amount spent, or earned for an income budget; refunds exceeding spending count as zero */
    val used: BigDecimal get() = usedAmount(limit, balance)

    fun isStarted(today: LocalDate): Boolean = periodStart == null || periodStart.date <= today

    fun bar(today: LocalDate): BudgetBar {
        val bar = BudgetBar.of(percent, periodStart, periodEnd, today, isIncome = isIncome(limit, balance))
        return if (limit.isZero() && !used.isZero()) bar.copy(status = BudgetBar.Status.Overspent) else bar
    }

    /** Days left and amount per day are counted from today, so they make no sense before the period starts */
    fun hint(today: LocalDate): BudgetHint =
        BudgetHint.of(limit, balance, periodEnd.takeIf { isStarted(today) }, today)

    companion object {
        val Empty = BudgetUiModel(
            id = emptyGuid(),
            period = "",
            name = "",
            limit = BigDecimal.ZERO,
            balance = BigDecimal.ZERO
        )

        // A positive limit with spending is a spending budget entered without the minus sign
        internal fun isIncome(limit: BigDecimal, balance: BigDecimal): Boolean =
            limit > BigDecimal.ZERO && balance > BigDecimal.ZERO

        private fun usedAmount(limit: BigDecimal, balance: BigDecimal): BigDecimal =
            if (balance > BigDecimal.ZERO && !isIncome(limit, balance)) BigDecimal.ZERO else balance.abs()

        private fun usedShare(limit: BigDecimal, balance: BigDecimal): Float {
            val used = usedAmount(limit, balance)
            return when {
                used.isZero() -> 0f
                limit.isZero() -> 1f
                else -> used.divide(limit.abs(), BigDecimalTypeConverter.DECIMAL_MODE).toFloat()
            }
        }
    }
}
