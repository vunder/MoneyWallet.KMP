package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.persistentListOf
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.title_schedule
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import kotlin.uuid.Uuid

@Composable
internal fun SchedulesWidget(
    schedules: ImmutableList<ScheduleUiModel>,
    onClick: (Uuid) -> Unit,
    onLongClick: (ScheduleUiModel) -> Unit
) {
    if (schedules.isEmpty()) return
    Column(Modifier.fillMaxWidth()) {
        WidgetTitle(stringResource(Res.string.title_schedule), "schedules-title")
        schedules.forEach {
            key(it.id) {
                ScheduleItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    item = it,
                    onClick = { onClick(it.id) },
                    onLongClick = { onLongClick(it) }
                )
            }
        }
    }
}

@Preview(heightDp = 300)
@Composable
private fun PreviewSchedulesWidget() {
    AppTheme {
        SchedulesWidget(
            schedules = persistentListOf(
                ScheduleUiModel(
                    id = Uuid.random(),
                    date = TransactionDate(year = null, dateText = "12.06", timeText = "", value = LocalDateTime(2026, 6, 12, 0, 0)),
                    amount = Amount.ExpenseAmount("-1 950 Kč", BigDecimal.fromInt(-1950)),
                    accountName = "Debit card",
                    receiverName = "Mobile operator",
                    type = ScheduleType.EveryMonth,
                    overdueType = ScheduleOverdue.Overdue(2)
                ),
                ScheduleUiModel(
                    id = Uuid.random(),
                    date = TransactionDate(year = null, dateText = "14.06", timeText = "", value = LocalDateTime(2026, 6, 14, 0, 0)),
                    amount = Amount.ExpenseAmount("-464.70 Kč", BigDecimal.fromInt(-465)),
                    accountName = "Credit card",
                    receiverName = "Streaming",
                    type = ScheduleType.EveryMonth,
                    overdueType = ScheduleOverdue.Today
                ),
                ScheduleUiModel(
                    id = Uuid.random(),
                    date = TransactionDate(year = null, dateText = "15.06", timeText = "", value = LocalDateTime(2026, 6, 15, 0, 0)),
                    amount = Amount.IncomeAmount("+85 000 Kč", BigDecimal.fromInt(85000)),
                    accountName = "Debit card",
                    categoryName = "Salary",
                    type = ScheduleType.EveryMonth,
                    overdueType = ScheduleOverdue.Tomorrow
                ),
                ScheduleUiModel(
                    id = Uuid.random(),
                    date = TransactionDate(year = null, dateText = "18.06", timeText = "", value = LocalDateTime(2026, 6, 18, 0, 0)),
                    amount = Amount.TransferAmount("-5 000 Kč", BigDecimal.fromInt(-5000), isIncome = false),
                    accountName = "Debit card",
                    otherAccountName = "Savings",
                    type = ScheduleType.EveryMonth,
                    overdueType = ScheduleOverdue.Later(5),
                    isLastOccurrence = true
                )
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}
