package ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_drop_down_24
import moneywallet.composeapp.generated.resources.recurring_template
import moneywallet.composeapp.generated.resources.recurring_template_every_day
import moneywallet.composeapp.generated.resources.recurring_template_every_day_of_month
import moneywallet.composeapp.generated.resources.recurring_template_every_day_of_week
import moneywallet.composeapp.generated.resources.recurring_template_every_day_of_year
import moneywallet.composeapp.generated.resources.recurring_template_every_days_of_week
import moneywallet.composeapp.generated.resources.recurring_template_every_first_business_day_of_month
import moneywallet.composeapp.generated.resources.recurring_template_every_last_business_day_of_month
import moneywallet.composeapp.generated.resources.recurring_template_every_last_day_of_month
import moneywallet.composeapp.generated.resources.recurring_template_every_n_days
import moneywallet.composeapp.generated.resources.recurring_template_every_n_moths
import moneywallet.composeapp.generated.resources.recurring_template_every_n_weeks
import moneywallet.composeapp.generated.resources.recurring_template_every_some_day_of_week_of_month
import moneywallet.composeapp.generated.resources.recurring_template_once
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun RecurringTypeSelector(
    modifier: Modifier = Modifier,
    value: State<ScheduleType>,
    onValueChange: (ScheduleType) -> Unit
) {
    var dropDownMenu by remember { mutableStateOf(false) }
    val items = mapOf(
        ScheduleType.Once to stringResource(Res.string.recurring_template_once),
        ScheduleType.EveryDay to stringResource(Res.string.recurring_template_every_day),
        ScheduleType.EveryNDays to stringResource(Res.string.recurring_template_every_n_days),
        ScheduleType.EveryWeek to stringResource(Res.string.recurring_template_every_day_of_week),
        ScheduleType.EveryNWeeks to stringResource(Res.string.recurring_template_every_n_weeks),
        ScheduleType.EveryMonth to stringResource(Res.string.recurring_template_every_day_of_month),
        ScheduleType.LastDayOfEveryMonth to stringResource(Res.string.recurring_template_every_last_day_of_month),
        ScheduleType.EveryNMonths to stringResource(Res.string.recurring_template_every_n_moths),
        ScheduleType.EveryYear to stringResource(Res.string.recurring_template_every_day_of_year),
        ScheduleType.EveryDaysOfWeek to stringResource(Res.string.recurring_template_every_days_of_week),
        ScheduleType.EverySomeDayOfWeekOfMonth to stringResource(Res.string.recurring_template_every_some_day_of_week_of_month),
        ScheduleType.EveryFirstBankingDayOfMonth to stringResource(Res.string.recurring_template_every_first_business_day_of_month),
        ScheduleType.EveryLastBankingDayOfMonth to stringResource(Res.string.recurring_template_every_last_business_day_of_month)
    )

    Column(modifier = modifier.clickable { dropDownMenu = true }) {
        Text(
            stringResource(Res.string.recurring_template),
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f),
                text = items[value.value] ?: "",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp
            )
            Icon(
                painterResource(Res.drawable.baseline_arrow_drop_down_24),
                null,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        DropdownMenu(expanded = dropDownMenu, onDismissRequest = { dropDownMenu = false }) {
            items.forEach {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = it.value,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        dropDownMenu = false
                        onValueChange(it.key)
                    }
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewRecurringTypeSelector() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        RecurringTypeSelector(
            value = remember { mutableStateOf(ScheduleType.EveryWeek) },
            onValueChange = {}
        )
    }
}
