package ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun RecurringTypeSelector(
    modifier: Modifier = Modifier,
    value: State<ScheduleType>,
    onValueChange: (ScheduleType) -> Unit
) {
    var dropDownMenu by remember { mutableStateOf(false) }
    val localContext = LocalContext.current
    val items = remember {
        mapOf(
            ScheduleType.Once to localContext.getString(R.string.recurring_template_once),
            ScheduleType.EveryDay to localContext.getString(R.string.recurring_template_every_day),
            ScheduleType.EveryNDays to localContext.getString(R.string.recurring_template_every_n_days),
            ScheduleType.EveryWeek to localContext.getString(R.string.recurring_template_every_day_of_week),
            ScheduleType.EveryNWeeks to localContext.getString(R.string.recurring_template_every_n_weeks),
            ScheduleType.EveryMonth to localContext.getString(R.string.recurring_template_every_day_of_month),
            ScheduleType.LastDayOfEveryMonth to localContext.getString(R.string.recurring_template_every_last_day_of_month),
            ScheduleType.EveryNMonths to localContext.getString(R.string.recurring_template_every_n_moths),
            ScheduleType.EveryYear to localContext.getString(R.string.recurring_template_every_day_of_year),
            ScheduleType.EveryDaysOfWeek to localContext.getString(R.string.recurring_template_every_days_of_week),
            ScheduleType.EverySomeDayOfWeekOfMonth to localContext.getString(R.string.recurring_template_every_some_day_of_week_of_month),
            ScheduleType.EveryFirstBankingDayOfMonth to localContext.getString(R.string.recurring_template_every_first_business_day_of_month),
            ScheduleType.EveryLastBankingDayOfMonth to localContext.getString(R.string.recurring_template_every_last_business_day_of_month)
        )
    }

    Column(modifier = modifier.clickable { dropDownMenu = true }) {
        Text(
            stringResource(id = R.string.recurring_template),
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
                Icons.Default.ArrowDropDown,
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

@PreviewLightDark
@Composable
private fun PreviewRecurringTypeSelector() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        RecurringTypeSelector(
            value = remember { mutableStateOf(ScheduleType.EveryWeek) },
            onValueChange = {}
        )
    }
}