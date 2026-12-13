package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.compose.runtime.Immutable
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf

/** One row of the Next 7 days widget (#86): [isNearest] rows allow pay / skip / postpone; [missed] > 1 on overdue rows. */
@Immutable
data class NextDaysRow(val model: ScheduleUiModel, val isNearest: Boolean, val missed: Int = 0)

/** Next 7 days widget (#86). Sums in the main currency, transfers excluded; [overdueTotal] counts every missed occurrence. */
@Immutable
data class NextSevenDaysUiState(
    val overdue: ImmutableList<NextDaysRow> = persistentListOf(),
    val upcoming: ImmutableList<NextDaysRow> = persistentListOf(),
    val overdueTotal: BigDecimal = BigDecimal.ZERO,
    val overdueTotalText: String = "",
    val total: BigDecimal = BigDecimal.ZERO,
    val totalText: String = ""
) {
    val isEmpty: Boolean get() = overdue.isEmpty() && upcoming.isEmpty()

    companion object {
        val Empty = NextSevenDaysUiState()
    }
}
