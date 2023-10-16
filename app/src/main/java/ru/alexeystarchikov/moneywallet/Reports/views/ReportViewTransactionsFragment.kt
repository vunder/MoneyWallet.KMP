package ru.alexeystarchikov.moneywallet.Reports.views

import android.os.Bundle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.preference.PreferenceManager
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.calendar.CalendarViewFragment
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getDateYear
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountTransferColor
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Locale

class ReportViewTransactionsFragment : ReportViewFragmentBase() {
    private lateinit var _dateFormat: SimpleDateFormat
    private val _timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private var _showTime = false

    private val editTransactionObserver =
        registerForActivityResult(CalendarViewFragment.TransactionEditActivityContract()) { changed ->
            if (changed)
                viewModel.forceRefresh()
        }

    @Composable
    override fun ComposableContent() {
        val transactions = viewModel.getTransactions().collectAsLazyPagingItems()

        LazyColumn {
            items(
                count = transactions.itemCount,
                key = { index -> transactions[index]?.id ?: emptyGuid() }
            ) {
                val t = transactions[it]
                if (t != null) {
                    TransactionItem(
                        item = TransactionDetails(
                            transaction = t,
                            currencyId = emptyGuid(),
                            currency = Currency.UNKNOWN
                        )
                    ) { editTransactionObserver.launch(t.id) }
                }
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _dateFormat = SimpleDateFormat(
            PreferencesHelper.getTransactionDateFormat(requireContext()),
            Locale.getDefault()
        )
        _showTime = PreferenceManager.getDefaultSharedPreferences(requireContext())
            .getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false)
    }

    @Composable
    fun TransactionItem(item: TransactionDetails, onClick: () -> Unit) {
        ConstraintLayout(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp)
                .clickable(onClick = onClick)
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
                    text = _dateFormat.format(item.transaction.date),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 12.sp
                )
                //Time
                if (_showTime)
                    Text(
                        text = _timeFormat.format(item.transaction.date),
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
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                val paymentDestText = getTransactionDestString(item)
                if (paymentDestText.isNotBlank())
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = paymentDestText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                //Memo
                val memoText = MemoTemplatesHelper.processTemplates(
                    LocalContext.current,
                    item.transaction.memo,
                    item.transaction.date
                ) ?: ""
                if (memoText.isNotBlank())
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = memoText,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface,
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
}
