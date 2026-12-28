package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil

/**
 * Progress bar of a budget (#201). All positions are fractions of the bar width. The bar is as long as the limit,
 * or as the actual spend when the budget is overspent.
 */
@Immutable
data class BudgetBar(
    val fill: Float,
    /** Share of the budget period that has passed by the start of today; null when today is outside the period or the period is open-ended */
    val today: Float?,
    /** Position of the limit, only when the budget is overspent */
    val limit: Float?,
    val status: Status
) {
    enum class Status { Normal, Warning, Overspent }

    companion object {
        private const val WARNING_PERCENT = 0.7f

        /** [percent]: used share of the limit, 1 = 100%; [end] is exclusive; an income budget ([isIncome]) has no warnings */
        fun of(
            percent: Float,
            start: LocalDateTime?,
            end: LocalDateTime?,
            today: LocalDate,
            isIncome: Boolean = false
        ): BudgetBar {
            val isOverspent = percent > 1f && !isIncome
            val scale = if (isOverspent) 1f / percent else 1f
            return BudgetBar(
                fill = percent.coerceIn(0f, 1f),
                today = passedShare(start, end, today)?.let { it * scale },
                limit = scale.takeIf { isOverspent },
                status = when {
                    isOverspent -> Status.Overspent
                    percent >= WARNING_PERCENT && !isIncome -> Status.Warning
                    else -> Status.Normal
                }
            )
        }

        private fun passedShare(start: LocalDateTime?, end: LocalDateTime?, today: LocalDate): Float? {
            if (start == null || end == null || today < start.date || today >= end.date) return null
            return start.date.daysUntil(today).toFloat() / start.date.daysUntil(end.date)
        }
    }
}
