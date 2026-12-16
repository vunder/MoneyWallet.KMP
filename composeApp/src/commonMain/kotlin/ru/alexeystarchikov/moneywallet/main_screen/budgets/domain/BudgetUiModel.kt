package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import kotlin.uuid.Uuid

@Immutable
data class BudgetUiModel(
    val id: Uuid,
    val period: String,
    val name: String,
    val percent: Float,
    val percentText: String,
    val limit: BigDecimal,
    val limitText: String,
    val balance: BigDecimal,
    val balanceText: String,
    val isUpcoming: Boolean = false,
    val isCompleted: Boolean = false,
    /** End of the budget period (exclusive), used to sort completed budgets */
    val periodEnd: LocalDateTime? = null,
    /** Start of the budget period (inclusive) */
    val periodStart: LocalDateTime? = null
) {
    companion object {
        val Empty = BudgetUiModel(
            id = emptyGuid(),
            "",
            "",
            0f,
            "",
            BigDecimal.ZERO,
            "",
            BigDecimal.ZERO,
            ""
        )
    }
}
