package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring.BusinessDaysOnlyComponent
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring.DayOfWeekComponent
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring.DaysOfWeekComponent
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring.ExecuteAutomaticallyComponent
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring.GenerateNumberComponent
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring.RecurringPeriodComponent
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring.RecurringRepeatCountComponent
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring.RecurringStartDateComponent
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring.RecurringTypeSelector
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring.WeekOfMonthComponent

@Composable
fun TransactionEditRecurringContent(
    modifier: Modifier = Modifier,
    type: State<ScheduleType>,
    onTypeChange: (ScheduleType) -> Unit,
    date: State<TransactionDate>,
    period: State<String>,
    onPeriodChange: (String) -> Unit,
    firstDayOfWeek: Int,
    weekDays: ImmutableList<String>,
    dayOfWeek: State<Int>,
    onDayOfWeekChange: (Int) -> Unit,
    daysOfWeek: State<ImmutableList<Int>>,
    onDaysOfWeekChange: (List<Int>) -> Unit,
    weekOfMonth: State<Int>,
    onWeekOfMonthChange: (Int) -> Unit,
    repeatCount: State<String>,
    onRepeatCountChange: (String) -> Unit,
    businessDays: State<Boolean>,
    onBusinessDaysChange: (Boolean) -> Unit,
    executeAutomatically: State<Boolean>,
    onExecuteAutomaticallyChange: (Boolean) -> Unit,
    generateNumber: State<Boolean>,
    onGenerateNumberChange: (Boolean) -> Unit
) {
    val typeValue = type.value
    val hasPeriod = remember(typeValue) { typeValue.hasPeriod() }
    val isRepeatable = remember(typeValue) { typeValue.isRepeatable() }
    val everyDaysOfWeek = remember(typeValue) { typeValue == ScheduleType.EveryDaysOfWeek }
    val everySomeDayOfWeekOfMonth =
        remember(typeValue) { typeValue == ScheduleType.EverySomeDayOfWeekOfMonth }
    val useBankingDays =
        remember(typeValue) {
            typeValue != ScheduleType.EveryFirstBankingDayOfMonth
                    && typeValue != ScheduleType.EveryLastBankingDayOfMonth
                    && typeValue != ScheduleType.Once
        }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState())
    ) {
        RecurringTypeSelector(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            value = type,
            onValueChange = onTypeChange
        )

        Spacer(Modifier.size(8.dp))

        RecurringStartDateComponent(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            value = date
        )

        Spacer(Modifier.size(8.dp))

        if (hasPeriod) {
            RecurringPeriodComponent(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                value = period,
                onValueChange = onPeriodChange
            )

            Spacer(Modifier.size(8.dp))
        }

        if (everySomeDayOfWeekOfMonth) {
            DayOfWeekComponent(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                firstDayOfWeek = firstDayOfWeek,
                weekDays = weekDays,
                value = dayOfWeek,
                onValueChange = onDayOfWeekChange
            )

            Spacer(Modifier.size(8.dp))

            WeekOfMonthComponent(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                value = weekOfMonth,
                onValueChange = onWeekOfMonthChange
            )

            Spacer(Modifier.size(8.dp))
        }

        if (everyDaysOfWeek) {
            DaysOfWeekComponent(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                firstDayOfWeek = firstDayOfWeek,
                weekDays = weekDays,
                value = daysOfWeek,
                onValueChange = onDaysOfWeekChange
            )

            Spacer(Modifier.size(8.dp))
        }

        if (isRepeatable) {
            RecurringRepeatCountComponent(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                value = repeatCount,
                onValueChange = onRepeatCountChange
            )

            Spacer(Modifier.size(8.dp))
        }

        if (useBankingDays) {
            BusinessDaysOnlyComponent(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                value = businessDays,
                onValueChange = onBusinessDaysChange
            )

            Spacer(Modifier.size(8.dp))
        }

        ExecuteAutomaticallyComponent(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            value = executeAutomatically,
            onValueChange = onExecuteAutomaticallyChange
        )

        Spacer(Modifier.size(8.dp))

        GenerateNumberComponent(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            value = generateNumber,
            onValueChange = onGenerateNumberChange
        )
    }
}

@Preview
@Composable
private fun PreviewTransactionEditRecurringContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        TransactionEditRecurringContent(
            type = remember { mutableStateOf(ScheduleType.EveryWeek) },
            onTypeChange = {},
            date = remember {
                mutableStateOf(
                    TransactionDate(
                        null,
                        "24.06.2024",
                        "",
                        currentLocalDateTime()
                    )
                )
            },
            period = remember { mutableStateOf("") },
            onPeriodChange = {},
            firstDayOfWeek = 1,
            weekDays = persistentListOf("пн", "вт", "ср", "чт", "пт", "сб", "вс"),
            dayOfWeek = remember { mutableIntStateOf(1) },
            onDayOfWeekChange = {},
            daysOfWeek = remember { mutableStateOf(persistentListOf(0, 2, 6)) },
            onDaysOfWeekChange = {},
            weekOfMonth = remember { mutableIntStateOf(3) },
            onWeekOfMonthChange = {},
            repeatCount = remember { mutableStateOf("") },
            onRepeatCountChange = {},
            businessDays = remember { mutableStateOf(false) },
            onBusinessDaysChange = {},
            executeAutomatically = remember { mutableStateOf(false) },
            onExecuteAutomaticallyChange = {},
            generateNumber = remember { mutableStateOf(false) },
            onGenerateNumberChange = {},
        )
    }
}
