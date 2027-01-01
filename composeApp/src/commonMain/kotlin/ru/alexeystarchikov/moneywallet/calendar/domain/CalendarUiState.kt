package ru.alexeystarchikov.moneywallet.calendar.domain

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextDaysRow
import ru.alexeystarchikov.moneywallet.persistentListOf
import kotlin.uuid.Uuid

/** Calendar page (#214) in the [month]; [days] has only the days with payments */
@Immutable
data class CalendarUiState(
    val month: YearMonth,
    val today: LocalDate,
    val summary: CalendarSummary,
    val days: Map<LocalDate, CalendarDayUiModel>
)

/** Totals of the month in the main currency; no planned parts when nothing is planned */
@Immutable
data class CalendarSummary(
    val income: String,
    val expenses: String,
    val net: String,
    val plannedIncome: String? = null,
    val plannedExpenses: String? = null
)

/** [total] and [shortTotal], which fits a day cell, are null when the day has only transfers; [sign] is the one of the total */
@Immutable
data class CalendarDayUiModel(
    val total: String?,
    val shortTotal: String?,
    val sign: Int,
    val planned: ImmutableList<CalendarRow> = persistentListOf(),
    val done: ImmutableList<CalendarRow> = persistentListOf()
) {
    val hasOverdue = planned.any { it.isOverdue }
    val paymentCount = planned.size + done.size
}

/** A completed transaction is shown with the same fields as a scheduled one, so they share the model */
@Immutable
data class CalendarRow(val row: NextDaysRow, val isOverdue: Boolean = false)

@Immutable
data class CalendarAccount(val id: Uuid, val name: String)
