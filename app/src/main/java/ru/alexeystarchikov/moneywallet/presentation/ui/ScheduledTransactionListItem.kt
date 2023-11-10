package ru.alexeystarchikov.moneywallet.presentation.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getDateYear
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun ScheduledTransactionListItem(
    item: ScheduleDetails,
    formatDateProvider: (Date) -> String,
    onClick: () -> Unit
) {
    val calendar = java.util.Calendar.getInstance(Locale.getDefault())
    calendar.time = item.transaction.nextPayDate
    calendar.resetTime()
    val highLightCalendar = java.util.Calendar.getInstance(Locale.getDefault())
    highLightCalendar.resetTime()
    val highlightColor = if (calendar < highLightCalendar)
        customColors.amountNegativeColor
    else if (calendar == highLightCalendar) {
        customColors.todayColor
    } else {
        highLightCalendar.add(java.util.Calendar.DATE, 2)
        if (calendar <= highLightCalendar)
            customColors.amountPositiveColor
        else
            Color.Transparent
    }
    val localDensity = LocalDensity.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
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
                .padding(start = 10.dp)
        ) {
            val once = item.transaction.type === ScheduleType.Once
            DrawableResource(
                drawableResId = if (once) R.drawable.ic_insert_invitation_black_24dp else R.drawable.ic_repeat_black_24dp
            )
            Column {
                //Year
                val year = item.transaction.nextPayDate.getDateYear()
                if (year != DateTimeHelper.year) {
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = year.toString(),
                        textAlign = TextAlign.End,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 9.sp
                    )
                }
                //Date
                Text(
                    text = formatDateProvider(item.transaction.nextPayDate),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 12.sp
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
                    color = MaterialTheme.colorScheme.onSurface,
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
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            //Project
            if (item.hasSplits || !item.projectName.isNullOrBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = if (item.hasSplits) stringResource(id = R.string.has_splits_text) else item.projectName!!,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            //Memo
            if (!item.transaction.memo.isNullOrBlank())
                Text(
                    text = MemoTemplatesHelper.processTemplates(
                        LocalContext.current,
                        item.transaction.memo,
                        item.transaction.nextPayDate
                    ) ?: "",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 12.sp
                )
        }

        Column(
            modifier = Modifier,
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = item.currency.amountToText(item.transaction.amount),
                fontSize = 14.sp,
                color = when {
                    item.transaction.otherTransactionId != null -> customColors.amountTransferColor
                    item.transaction.amount > BigDecimal.ZERO -> customColors.amountPositiveColor
                    else -> customColors.amountNegativeColor
                }
            )
            Text(
                text = item.accountName ?: "[unknown]",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun getScheduleCategoryString(item: ScheduleDetails): String {
    if (item.transaction.otherTransactionId != null) {
        return stringResource(
            id = R.string.schedule_transfer_source,
            if (item.transaction.amount < BigDecimal.ZERO)
                item.accountName ?: "<unknown>"
            else
                item.otherAccountName ?: "<unknown>",
        )
    }
    return item.categoryName ?: ""
}

@Composable
private fun getScheduleReceiverString(item: ScheduleDetails): String {
    if (item.transaction.otherTransactionId != null) {
        return stringResource(
            id = R.string.schedule_transfer_dest,
            if (item.transaction.amount < BigDecimal.ZERO)
                item.otherAccountName ?: "<unknown>"
            else
                item.accountName ?: "<unknown>",
        )
    }
    return item.receiverName ?: ""
}

private val currencyForPreview = Currency(
    name = "Foo",
    suffix = "$",
    isoCode = "USD",
    digits = 2,
    prefix = true,
    main = false
)
private val dateFormat = SimpleDateFormat("dd.MM", Locale.US)

@Preview(heightDp = 100)
@Composable
fun ScheduledIncomePreview() {
    ScheduledTransactionListItem(
        item = ScheduleDetails(
            transaction = ScheduledTransaction(
                amount = BigDecimal(900),
                memo = "Weekly check",
                nextPayDate = Date.from(
                    LocalDateTime.now()
                        .plusDays(1)
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                )
            ),
            accountName = "Bank Account",
            receiverName = "A&B",
            categoryName = "Salary",
            projectName = "Work",
            currencyID = emptyGuid(),
            currency = currencyForPreview
        ),
        formatDateProvider = dateFormat::format,
        onClick = {}
    )
}

@Preview(heightDp = 100)
@Composable
fun ScheduledExpensePreview() {
    ScheduledTransactionListItem(
        item = ScheduleDetails(
            transaction = ScheduledTransaction(
                amount = BigDecimal(-80.99),
                memo = "Some new clothes"
            ),
            accountName = "Test account",
            receiverName = "C&A",
            categoryName = "Clothes",
            projectName = "Wife",
            currencyID = emptyGuid(),
            currency = currencyForPreview
        ),
        formatDateProvider = dateFormat::format,
        onClick = {}
    )
}

@Preview(heightDp = 100)
@Composable
fun ScheduledTransferPreview() {
    ScheduledTransactionListItem(
        item = ScheduleDetails(
            transaction = ScheduledTransaction(
                amount = BigDecimal(100.4),
                memo = "Money flow",
                otherTransactionId = UUID.randomUUID()
            ),
            accountName = "Test account",
            projectName = "Wife",
            currencyID = emptyGuid(),
            currency = currencyForPreview,
            otherAccountName = "Bank Account",
            otherAccountType = AccountType.BankAccount
        ),
        formatDateProvider = dateFormat::format,
        onClick = {}
    )
}
