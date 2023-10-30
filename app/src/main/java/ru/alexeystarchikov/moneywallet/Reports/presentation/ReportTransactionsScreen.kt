package ru.alexeystarchikov.moneywallet.Reports.presentation

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.getDateYear
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountTransferColor
import java.math.BigDecimal
import java.util.Date
import java.util.UUID

@Composable
fun ReportTransactionsScreen(
    transactions: List<TransactionDetails>,
    formatDate: (Date) -> String,
    showTime: Boolean,
    formatTime: (Date) -> String,
    onClick: (UUID) -> Unit
) {
    Log.d("report", "ReportTransactionsScreen ${transactions.size}")
    val localContext = LocalContext.current
    val preserveDecimals = remember { PreferencesHelper.getPreserveDecimals(localContext) }

    LazyColumn(modifier = Modifier.padding(horizontal = 8.dp)) {
        items(
            items = transactions,
            key = { item -> item.transaction.id }
        ) { transaction ->
            transaction.currency.setPreserveDecimals(preserveDecimals)
            TransactionItem(
                item = transaction,
                formatDate = formatDate,
                showTime = showTime,
                formatTime = formatTime,
                onClick = onClick
            )
        }
        // transactions.loadState.refresh - FIRST LOAD
        // transactions.loadState.append - Pagination
//            if (transactions.loadState.refresh is LoadState.Loading) {
//                item {
//                    Column(
//                        modifier = Modifier
//                            .fillMaxWidth(),
//                        horizontalAlignment = Alignment.CenterHorizontally,
//                        verticalArrangement = Arrangement.Center,
//                    ) {
//                        Text(
//                            modifier = Modifier
//                                .padding(8.dp),
//                            text = "Refresh Loading"
//                        )
//
//                        CircularProgressIndicator(color = Color.Black)
//                    }
//                }
//            }
    }
}

@Composable
fun TransactionItem(
    item: TransactionDetails,
    formatDate: (Date) -> String,
    showTime: Boolean,
    formatTime: (Date) -> String,
    onClick: (UUID) -> Unit
) {
    ConstraintLayout(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = { onClick(item.transaction.id) })
            .padding(vertical = 10.dp)
    ) {
        val (iconsLayout, dateAndNumberLayout, categoryLayout, amountLayout) = createRefs()

        ConstraintLayout(
            modifier = Modifier
                .constrainAs(iconsLayout) {
                    top.linkTo(parent.top)
                    start.linkTo(parent.start)
                }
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
                .constrainAs(dateAndNumberLayout) {
                    start.linkTo(iconsLayout.end)
                    top.linkTo(parent.top)
                }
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
                text = formatDate(item.transaction.date),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp
            )
            //Time
            if (showTime)
                Text(
                    text = formatTime(item.transaction.date),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 9.sp
                )
            //Number
            if (!item.transaction.number.isNullOrBlank())
                Text(
                    text = item.transaction.number?.trim() ?: "",
                    fontSize = 8.sp
                )
        }

        Column(
            modifier = Modifier
                .constrainAs(categoryLayout) {
                    width = Dimension.fillToConstraints
                    start.linkTo(dateAndNumberLayout.end, margin = 8.dp)
                    end.linkTo(amountLayout.start, margin = 8.dp)
                    top.linkTo(parent.top)
                    bottom.linkTo(parent.bottom)
                }
        ) {
            //Category or transfer
            val paymentSourceText = getTransactionSourceString(item)
            if (paymentSourceText.isNotBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = paymentSourceText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            val paymentDestText = getTransactionDestString(item)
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
                    color = MaterialTheme.colorScheme.onSurface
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
                .constrainAs(amountLayout) {
                    end.linkTo(parent.end)
                    top.linkTo(parent.top)
                },
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = item.currency.amountToText(item.transaction.amount),
                fontSize = 14.sp,
                color = when {
                    item.transaction.otherTransactionId != null -> AmountTransferColor
                    item.transaction.amount > BigDecimal.ZERO -> AmountPositiveColor
                    else -> AmountNegativeColor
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
fun getTransactionSourceString(item: TransactionDetails): String {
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
fun getTransactionDestString(item: TransactionDetails): String {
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
