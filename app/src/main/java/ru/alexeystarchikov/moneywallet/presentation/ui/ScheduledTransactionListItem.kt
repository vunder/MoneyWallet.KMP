package ru.alexeystarchikov.moneywallet.presentation.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ScheduledTransactionListItem(
    item: ScheduleUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: () -> Unit = {}
) {
    val calendar = remember(item.date.value) {
        Calendar.getInstance(Locale.getDefault()).apply {
            time = item.date.value
            resetTime()
        }
    }
    val highLightCalendar = remember {
        Calendar.getInstance(Locale.getDefault()).apply { resetTime() }
    }
    val highLightCalendar2 = remember(highLightCalendar) {
        Calendar.getInstance(Locale.getDefault()).apply {
            resetTime()
            add(Calendar.DATE, 2)
        }
    }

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
    val localDensity = LocalDensity.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 10.dp)
            .then(modifier)
            .drawBehind {
                drawRect(
                    color = highlightColor,
                    size = this.size.copy(width = 10 * localDensity.density)
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = if (highlightColor != Color.Transparent) 10.dp else 0.dp)
        ) {
            val once = item.type === ScheduleType.Once
            Icon(if (once) Icons.Default.Today else Icons.Default.Repeat, null)
            Column(horizontalAlignment = Alignment.End) {
                //Year
                item.date.year?.let {
                    Text(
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
                    text = if (item.hasSplits) stringResource(id = R.string.has_splits_text) else item.projectName!!,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                )
            //Memo
            if (!item.memo.isNullOrBlank())
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    text = item.memo,
                    fontSize = 10.sp,
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    lineHeight = 12.sp
                )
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

@Composable
private fun getScheduleCategoryString(item: ScheduleUiModel): String {
    if (item.amount is Amount.TransferAmount) {
        return stringResource(
            id = R.string.schedule_transfer_source,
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
            id = R.string.schedule_transfer_dest,
            if (!item.amount.isIncome)
                item.otherAccountName ?: "<unknown>"
            else
                item.accountName ?: "<unknown>",
        )
    }
    return item.receiverName ?: ""
}

@Preview(heightDp = 100)
@Composable
fun PreviewScheduledIncome() {
    ScheduledTransactionListItem(
        item = ScheduleUiModel(
            amount = Amount.IncomeAmount("$900.00", BigDecimal.ZERO),
            memo = "Weekly check",
            date = TransactionDate(
                year = null,
                dayMonth = LocalDate.now().plusDays(1),
                dateText = "20.11",
                timeText = "",
                value = Date.from(
                    LocalDateTime.now()
                        .plusDays(1)
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                )
            ),
            accountName = "Bank Account",
            receiverName = "A&B",
            categoryName = "Salary",
            projectName = "Work"
        ),
        onClick = {},
        onLongClick = {}
    )
}

@Preview(heightDp = 100)
@Composable
fun PreviewScheduledExpense() {
    ScheduledTransactionListItem(
        item = ScheduleUiModel(
            amount = Amount.ExpenseAmount("$-80.99", BigDecimal.ZERO),
            memo = "Some new clothes",
            date = TransactionDate(
                year = null,
                dayMonth = LocalDate.now(),
                dateText = "20.11",
                timeText = "",
                value = Date()
            ),
            accountName = "Test account",
            receiverName = "C&A",
            categoryName = "Clothes",
            projectName = "Wife",
        ),
        onClick = {}
    )
}

@Preview(heightDp = 100)
@Composable
fun PreviewScheduledTransfer() {
    ScheduledTransactionListItem(
        item = ScheduleUiModel(
            amount = Amount.TransferAmount("$100.4", BigDecimal.ZERO, true),
            memo = "Money flow",
            date = TransactionDate(
                year = 2025,
                dayMonth = LocalDate.now().plusDays(1),
                dateText = "20.11",
                timeText = "",
                value = Date.from(
                    LocalDateTime.now()
                        .plusDays(1)
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                )
            ),
            accountName = "Test account",
            projectName = "Wife",
            otherAccountName = "Bank Account",
            otherAccountType = AccountType.BankAccount,
            type = ScheduleType.Once
        ),
        onClick = {}
    )
}
