package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.delay
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_repeat_24
import moneywallet.composeapp.generated.resources.baseline_today_24
import moneywallet.transactions_kit.generated.resources.has_splits_text
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_day_after_tomorrow
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_day_before_yesterday
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_days_ago
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_days_later
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_today
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_tomorrow
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_yesterday
import moneywallet.composeapp.generated.resources.schedule_transfer_dest
import moneywallet.composeapp.generated.resources.schedule_transfer_source
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.math.abs
import kotlin.time.Duration.Companion.seconds

val ScheduleTitleBarColorKey = SemanticsPropertyKey<Color>("ScheduleTitleBarColor")
var SemanticsPropertyReceiver.scheduleTitleBarColor: Color by ScheduleTitleBarColorKey

@Composable
fun ScheduleItem(
    modifier: Modifier = Modifier,
    item: ScheduleUiModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val calendar = remember(item.date.value) {
        item.date.value.date
    }

    val currentDate = remember { mutableStateOf(currentLocalDateTime().date) }

    LaunchedEffect(currentDate.value) {
        val now = currentLocalDateTime()
        val tomorrowMidnight = now.date.plus(1, DateTimeUnit.DAY).atTime(LocalTime(0, 0))
        val hoursUntil = (tomorrowMidnight.hour - now.hour) % 24
        val minutesUntil = tomorrowMidnight.minute - now.minute
        val secondsUntil = tomorrowMidnight.second - now.second
        val totalSeconds = hoursUntil * 3600L + minutesUntil * 60L + secondsUntil
        delay(totalSeconds.seconds)
        currentDate.value = currentLocalDateTime().date
    }

    val highLightCalendar = currentDate.value
    val highLightCalendar2 = currentDate.value.plus(2, DateTimeUnit.DAY)
    val todayCalendar = currentDate.value

    val highlightColor = remember(calendar, highLightCalendar) {
        if (calendar < highLightCalendar)
            customColors.amountNegativeColor
        else if (calendar == highLightCalendar)
            customColors.todayColor
        else if (calendar <= highLightCalendar2)
            customColors.amountPositiveColor
        else
            Color.Transparent
    }
    val days = remember(calendar, todayCalendar) {
        calendar.daysUntil(todayCalendar)
    }
    val title = when (item.overdueType) {
        ScheduleOverdue.Overdue ->
            // %d days expired
            stringResource(Res.string.notifications_schedule_reminder_days_ago, abs(days))

        ScheduleOverdue.TheDayBeforeYesterday ->
            stringResource(Res.string.notifications_schedule_reminder_day_before_yesterday)

        ScheduleOverdue.Yesterday ->
            stringResource(Res.string.notifications_schedule_reminder_yesterday)

        ScheduleOverdue.Today ->
            stringResource(Res.string.notifications_schedule_reminder_today)

        ScheduleOverdue.Tomorrow ->
            stringResource(Res.string.notifications_schedule_reminder_tomorrow)

        ScheduleOverdue.TheDayAfterTomorrow ->
            stringResource(Res.string.notifications_schedule_reminder_day_after_tomorrow)

        else ->
            stringResource(Res.string.notifications_schedule_reminder_days_later, days)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .semantics { scheduleTitleBarColor = highlightColor }
            .then(modifier)
    ) {
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .background(color = highlightColor)
                .padding(horizontal = 4.dp, vertical = 1.dp),
            text = title,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        ) {
            Row(modifier = Modifier.fillMaxHeight()) {
                val once = item.type === ScheduleType.Once
                Icon(
                    painterResource(if (once) Res.drawable.baseline_today_24 else Res.drawable.baseline_repeat_24),
                    null
                )
                Column(horizontalAlignment = Alignment.End) {
                    //Year
                    item.date.year?.let {
                        Text(
                            modifier = Modifier.padding(end = 2.dp),
                            text = it.toString(),
                            textAlign = TextAlign.End,
                            style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            fontSize = 9.sp,
                            lineHeight = 11.sp
                        )
                    }
                    //Date
                    Text(
                        text = item.date.dateText,
                        style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        fontSize = 12.sp,
                        lineHeight = 14.sp
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            ) {
                //Category or transfer
                val categoryText = getScheduleCategoryString(item)
                if (categoryText.isNotBlank())
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = categoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 14.sp,
                        lineHeight = 16.sp,
                        style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    )
                //Receiver
                val receiverText = getScheduleReceiverString(item)
                if (receiverText.isNotBlank())
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = receiverText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    )
                //Project
                if (item.hasSplits || !item.projectName.isNullOrBlank())
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = if (item.hasSplits) stringResource(moneywallet.transactions_kit.generated.resources.Res.string.has_splits_text) else item.projectName!!,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 14.sp,
                        lineHeight = 16.sp,
                        style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    )
                //Memo
                if (!item.memo.isNullOrBlank()) {
                    Text(
                        text = item.memo,
                        fontSize = 10.sp,
                        style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        lineHeight = 12.sp
                    )
                }
                // Tags
                if (item.tags.isNotEmpty()) {
                    Spacer(Modifier.size(4.dp))
                    FlowRow {
                        item.tags.forEach {
                            Text(
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .background(
                                        MaterialTheme.colorScheme.inverseOnSurface,
                                        RoundedCornerShape(35)
                                    )
                                    .padding(horizontal = 4.dp),
                                text = it,
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = item.amount.text,
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = when (item.amount) {
                            is Amount.TransferAmount -> customColors.amountTransferColor
                            is Amount.IncomeAmount -> customColors.amountPositiveColor
                            else -> customColors.amountNegativeColor
                        }
                    )
                )
                Text(
                    text = item.accountName ?: "[unknown]",
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                )
            }
        }
    }
}

@Composable
private fun getScheduleCategoryString(item: ScheduleUiModel): String {
    if (item.amount is Amount.TransferAmount) {
        return stringResource(
            Res.string.schedule_transfer_source,
            if (!item.amount.isIncome)
                item.accountName ?: "<unknown>"
            else
                item.otherAccountName ?: "<unknown>",
        )
    }
    return item.categoryName ?: ""
}

@Composable
private fun getScheduleReceiverString(item: ScheduleUiModel): String {
    if (item.amount is Amount.TransferAmount) {
        return stringResource(
            Res.string.schedule_transfer_dest,
            if (!item.amount.isIncome)
                item.otherAccountName ?: "<unknown>"
            else
                item.accountName ?: "<unknown>",
        )
    }
    return item.receiverName ?: ""
}

@Preview//(heightDp = 100, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview//(heightDp = 100, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviewScheduleItemIncome() {
    AppTheme {
        ScheduleItem(
            item = ScheduleUiModel(
                amount = Amount.IncomeAmount("$900.00", BigDecimal.ZERO),
                memo = "Weekly check",
                date = TransactionDate(
                    year = null,
                    dateText = "20.11",
                    timeText = "",
                    value = currentLocalDateTime().let {
                        it.date.plus(1, DateTimeUnit.DAY).atTime(it.time)
                    }
                ),
                accountName = "Bank Account",
                receiverName = "A&B",
                categoryName = "Salary",
                projectName = "Work",
                tags = listOf("123", "ABc:1")
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}

@Preview//(heightDp = 100, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview//(heightDp = 100, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviewScheduleItemExpense() {
    AppTheme {
        ScheduleItem(
            item = ScheduleUiModel(
                amount = Amount.ExpenseAmount("$-80.99", BigDecimal.ZERO),
                memo = "Some new clothes",
                date = TransactionDate(
                    year = null,
                    dateText = "20.11",
                    timeText = "",
                    value = currentLocalDateTime()
                ),
                accountName = "Test account",
                receiverName = "C&A",
                categoryName = "Clothes",
                projectName = "Wife",
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}

@Preview//(heightDp = 100, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview//(heightDp = 100, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviewScheduleItemTransfer() {
    AppTheme {
        ScheduleItem(
            item = ScheduleUiModel(
                amount = Amount.TransferAmount("$100.4", BigDecimal.ZERO, true),
                memo = "Money flow",
                date = TransactionDate(
                    year = null,
                    dateText = "20.11",
                    timeText = "",
                    value = currentLocalDateTime().let {
                        it.date.plus(1, DateTimeUnit.DAY).atTime(it.time)
                    }
                ),
                accountName = "Test account",
                projectName = "Wife",
                otherAccountName = "Bank Account",
                otherAccountType = AccountType.BankAccount,
                type = ScheduleType.Once
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}
