package ru.alexeystarchikov.moneywallet.presentation.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getDateYear
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun TransactionListItem(
    item: TransactionDetails,
    formatDateProvider: (Date) -> String,
    formatTimeProvider: ((Date) -> String)?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        ConstraintLayout(
            modifier = Modifier
                .padding(top = 2.dp, end = 2.dp, start = 0.dp)
        ) {
            val (transactionIcon, locationIcon, imagesIcon, confirmationIcon) = createRefs()
            //Income or Expense
            DrawableResource(
                modifier = Modifier
                    .size(14.dp)
                    .constrainAs(transactionIcon) {
                        bottom.linkTo(parent.bottom, margin = 10.dp)
                        end.linkTo(parent.end, margin = 4.dp)
                        start.linkTo(parent.start, margin = 4.dp)
                        top.linkTo(parent.top, margin = 10.dp)
                    },
                drawableResId = when {
                    item.transaction.otherTransactionId != null -> R.drawable.ic_arrow_transfer_24dp
                    item.transaction.amount > BigDecimal.ZERO -> R.drawable.ic_arrow_income_24dp
                    else -> R.drawable.ic_arrow_expense_24dp
                }
            )
            //Location
            DrawableResource(
                modifier = Modifier
                    .size(if (item.hasLocation) 9.dp else 0.dp)
                    .constrainAs(locationIcon) {
                        bottom.linkTo(parent.bottom, margin = 5.dp)
                        start.linkTo(parent.start)
                    },
                drawableResId = R.drawable.ic_my_location_black_24dp
            )
            //Images
            DrawableResource(
                modifier = Modifier
                    .size(if (item.hasImages) 10.dp else 0.dp)
                    .constrainAs(imagesIcon) {
                        top.linkTo(parent.top, margin = 1.dp)
                        start.linkTo(parent.start)
                    },
                drawableResId = R.drawable.ic_attach_file_black_24dp
            )
            //Confirmation
            if (item.transaction.isConfirmed)
                DrawableResource(
                    modifier = Modifier
                        .size(10.dp)
                        .constrainAs(confirmationIcon) {
                            bottom.linkTo(parent.bottom, margin = 8.dp)
                            end.linkTo(parent.end)
                        },
                    drawableResId = R.drawable.ic_confirmed_black_24dp
                )
        }

        Column(
            modifier = Modifier
                .fillMaxHeight()
        ) {
            //Year
            val year = item.transaction.date.getDateYear()
            if (year != DateTimeHelper.year) {
                Text(
                    text = year.toString(),
                    textAlign = TextAlign.End,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 9.sp
                )
            }
            //Date
            Text(
                text = formatDateProvider(item.transaction.date),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp
            )
            //Time
            formatTimeProvider?.let {
                Text(
                    text = formatTimeProvider(item.transaction.date),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 9.sp
                )
            }
            //Number
            if (!item.transaction.number.isNullOrBlank())
                Text(
                    text = item.transaction.number?.trim() ?: "",
                    fontSize = 8.sp
                )
        }

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .weight(1f)
                .padding(horizontal = 8.dp)
        ) {
            //Category or transfer
            val paymentSourceText = getSourceString(item)
            if (paymentSourceText.isNotBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = paymentSourceText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            val paymentDestText = getDestString(item)
            if (paymentDestText.isNotBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = paymentDestText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            //Receiver
            if (!item.receiverName.isNullOrBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = item.receiverName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            //Project
            if (!item.projectName.isNullOrBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = item.projectName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            //Memo
            val memoText = item.transaction.memo ?: ""
            if (memoText.isNotBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = memoText,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 12.sp
                )
        }
        Column(
            modifier = Modifier
                .fillMaxHeight(),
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
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun TransactionListItem(
    item: TransactionUiModel,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        ConstraintLayout(
            modifier = Modifier
                .padding(top = 2.dp, end = 2.dp, start = 0.dp)
        ) {
            val (transactionIcon, locationIcon, imagesIcon, confirmationIcon) = createRefs()
            //Income or Expense
            DrawableResource(
                modifier = Modifier
                    .size(14.dp)
                    .constrainAs(transactionIcon) {
                        bottom.linkTo(parent.bottom, margin = 10.dp)
                        end.linkTo(parent.end, margin = 4.dp)
                        start.linkTo(parent.start, margin = 4.dp)
                        top.linkTo(parent.top, margin = 10.dp)
                    },
                drawableResId = when (item.amount) {
                    is Amount.TransferAmount -> R.drawable.ic_arrow_transfer_24dp
                    is Amount.IncomeAmount -> R.drawable.ic_arrow_income_24dp
                    else -> R.drawable.ic_arrow_expense_24dp
                }
            )
            //Location
            DrawableResource(
                modifier = Modifier
                    .size(if (item.hasLocation) 9.dp else 0.dp)
                    .constrainAs(locationIcon) {
                        bottom.linkTo(parent.bottom, margin = 5.dp)
                        start.linkTo(parent.start)
                    },
                drawableResId = R.drawable.ic_my_location_black_24dp
            )
            //Images
            DrawableResource(
                modifier = Modifier
                    .size(if (item.hasImages) 10.dp else 0.dp)
                    .constrainAs(imagesIcon) {
                        top.linkTo(parent.top, margin = 1.dp)
                        start.linkTo(parent.start)
                    },
                drawableResId = R.drawable.ic_attach_file_black_24dp
            )
            //Confirmation
            if (item.isConfirmed)
                DrawableResource(
                    modifier = Modifier
                        .size(10.dp)
                        .constrainAs(confirmationIcon) {
                            bottom.linkTo(parent.bottom, margin = 8.dp)
                            end.linkTo(parent.end)
                        },
                    drawableResId = R.drawable.ic_confirmed_black_24dp
                )
        }

        Column(
            modifier = Modifier
                .fillMaxHeight()
        ) {
            //Year
            item.date.year?.let {
                Text(
                    text = it.toString(),
                    textAlign = TextAlign.End,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 9.sp
                )
            }
            //Date
            Text(
                text = item.date.dateText,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp
            )
            //Time
            if (item.date.timeText.isNotBlank()) {
                Text(
                    text = item.date.timeText,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 9.sp
                )
            }
            //Number
            if (!item.number.isNullOrBlank())
                Text(
                    text = item.number.trim(),
                    fontSize = 8.sp
                )
        }

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .weight(1f)
                .padding(horizontal = 8.dp)
        ) {
            //Category or transfer
            val paymentSourceText = getSourceString(item)
            if (paymentSourceText.isNotBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = paymentSourceText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            val paymentDestText = getDestString(item)
            if (paymentDestText.isNotBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = paymentDestText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            //Receiver
            if (!item.receiverName.isNullOrBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = item.receiverName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            //Project
            if (!item.projectName.isNullOrBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = item.projectName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            //Memo
            val memoText = item.memo ?: ""
            if (memoText.isNotBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = memoText,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 12.sp
                )
        }
        Column(
            modifier = Modifier
                .fillMaxHeight(),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = item.amount.text,
                fontSize = 14.sp,
                color = when (item.amount) {
                    is Amount.TransferAmount -> customColors.amountTransferColor
                    is Amount.IncomeAmount -> customColors.amountPositiveColor
                    else -> customColors.amountNegativeColor
                }
            )
            Text(
                text = item.accountName ?: "[unknown]",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun getSourceString(item: TransactionDetails): String {
    if (item.transaction.otherTransactionId != null) {
        if (item.accountType == AccountType.Loan)
            return stringResource(
                id = if (item.transaction.amount > BigDecimal.ZERO)
                    R.string.transfer_from_debt_to_account_positive
                else
                    R.string.transfer_from_debt_to_account_negative
            )
        else if (item.otherAccountType == AccountType.Loan)
            return stringResource(
                id = if (item.transaction.amount > BigDecimal.ZERO)
                    R.string.transfer_from_account_to_debt_positive
                else
                    R.string.transfer_from_account_to_debt_negative
            )
        else
            return stringResource(
                id = if (item.transaction.amount < BigDecimal.ZERO) R.string.transfer_dest else R.string.transfer_source,
                item.otherAccountName ?: "<unknown>"
            )
    } else if (item.hasSplits)
        return stringResource(id = R.string.has_splits_text)
    else if (!item.categoryName.isNullOrBlank())
        return item.categoryName
    else
        return ""
}

@Composable
private fun getSourceString(item: TransactionUiModel): String {
    if (item.amount is Amount.TransferAmount) {
        if (item.accountType == AccountType.Loan)
            return stringResource(
                id = if (item.amount.isIncome)
                    R.string.transfer_from_debt_to_account_positive
                else
                    R.string.transfer_from_debt_to_account_negative
            )
        else if (item.otherAccountType == AccountType.Loan)
            return stringResource(
                id = if (item.amount.isIncome)
                    R.string.transfer_from_account_to_debt_positive
                else
                    R.string.transfer_from_account_to_debt_negative
            )
        else
            return stringResource(
                id = if (!item.amount.isIncome) R.string.transfer_dest else R.string.transfer_source,
                item.otherAccountName ?: "<unknown>"
            )
    } else if (item.hasSplits)
        return stringResource(id = R.string.has_splits_text)
    else if (!item.categoryName.isNullOrBlank())
        return item.categoryName
    else
        return ""
}

@Composable
private fun getDestString(item: TransactionDetails): String {
    if (item.transaction.otherTransactionId != null) {
        return if (item.accountType == AccountType.Loan)
            "[${item.accountName ?: "<unknown>"}]"
        else if (item.otherAccountType == AccountType.Loan)
            "[${item.otherAccountName ?: "<unknown>"}]"
        else
            stringResource(
                id = if (item.transaction.amount < BigDecimal.ZERO) R.string.transfer_source else R.string.transfer_dest,
                item.accountName ?: "<unknown>"
            )
    }
    return ""
}

@Composable
private fun getDestString(item: TransactionUiModel): String {
    if (item.amount is Amount.TransferAmount) {
        return if (item.accountType == AccountType.Loan)
            "[${item.accountName ?: "<unknown>"}]"
        else if (item.otherAccountType == AccountType.Loan)
            "[${item.otherAccountName ?: "<unknown>"}]"
        else
            stringResource(
                id = if (!item.amount.isIncome) R.string.transfer_source else R.string.transfer_dest,
                item.accountName ?: "<unknown>"
            )
    }
    return ""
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
private val timeFormat = SimpleDateFormat("HH:mm", Locale.US)

@Preview(heightDp = 100)
@Composable
fun TransactionIncomePreview() {
    TransactionListItem(
        TransactionDetails(
            transaction = Transaction(
                amount = BigDecimal(136543.89),
                memo = "Monthly salary for Nov 2023",
                isConfirmed = true
            ),
            accountName = "CitiBank",
            categoryName = "Incomes:Salary",
            projectName = "Work",
            currencyId = emptyGuid(),
            currency = currencyForPreview
        ),
        formatDateProvider = { dateFormat.format(it) },
        formatTimeProvider = null,
        onClick = {}
    )
}

@Preview(heightDp = 100)
@Composable
fun TransactionExpensePreview() {
    TransactionListItem(
        TransactionDetails(
            transaction = Transaction(
                amount = BigDecimal(-532.12),
                memo = "Some new clothes",
                date = Date.from(
                    LocalDateTime.of(2022, 10, 15, 15, 23)
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                )
            ),
            hasLocation = true,
            hasImages = true,
            accountName = "Test account",
            receiverName = "C&A",
            categoryName = "Clothes",
            projectName = "Wife",
            currencyId = emptyGuid(),
            currency = currencyForPreview
        ),
        formatDateProvider = dateFormat::format,
        formatTimeProvider = timeFormat::format,
        onClick = {}
    )
}

@Preview(heightDp = 120)
@Composable
fun TransferPreview() {
    TransactionListItem(
        TransactionDetails(
            transaction = Transaction(
                amount = BigDecimal(-532.12),
                memo = "Some new clothes",
                otherTransactionId = UUID.randomUUID()
            ),
            hasLocation = true,
            hasImages = true,
            accountName = "Test account",
            receiverName = "C&A",
            categoryName = "Clothes",
            projectName = "Wife",
            currencyId = emptyGuid(),
            currency = currencyForPreview,
            otherAccountName = "Bank Account",
            otherAccountType = AccountType.BankAccount
        ),
        formatDateProvider = { dateFormat.format(it) },
        formatTimeProvider = null,
        onClick = {}
    )
}
