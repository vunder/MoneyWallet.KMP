package ru.alexeystarchikov.moneywallet.transactions.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.layout.wrapContentHeight
import androidx.glance.layout.wrapContentSize
import androidx.glance.layout.wrapContentWidth
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

@Composable
fun TransactionItem(
    item: TransactionUiModel.DataUiModel,
    viewMode: ViewMode,
    onClick: Action
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .clickable(onClick)
            .padding(vertical = 10.dp)
    ) {
        if (viewMode > ViewMode.Slim) {
            Box(modifier = GlanceModifier.wrapContentSize()) {
                //Income or Expense
                Image(
                    provider = ImageProvider(
                        when (item.amount) {
                            is Amount.TransferAmount -> R.drawable.ic_arrow_transfer_24dp
                            is Amount.IncomeAmount -> R.drawable.ic_arrow_income_24dp
                            else -> R.drawable.ic_arrow_expense_24dp
                        }
                    ),
                    modifier = GlanceModifier
                        .size((14 + 8).dp)
                        .padding(start = 0.dp, top = 8.dp),
                    contentDescription = null
                )
                //Location
                if (item.hasLocation)
                    Box(modifier = GlanceModifier.padding(top = 18.dp)) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_my_location_black_24dp),
                            modifier = GlanceModifier.size(9.dp),
                            contentDescription = null
                        )
                    }
                //Images
                if (item.hasImages)
                    Box {
                        Image(
                            provider = ImageProvider(R.drawable.ic_attach_file_black_24dp),
                            contentDescription = null,
                            modifier = GlanceModifier.size(10.dp)
                        )
                    }
                //Confirmation
                if (item.isConfirmed)
                    Box(modifier = GlanceModifier.padding(start = 13.dp, top = 14.dp)) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_confirmed_black_24dp),
                            contentDescription = null,
                            modifier = GlanceModifier.size(10.dp),
                            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurface)
                        )
                    }
            }
        }

        Column(
            modifier = GlanceModifier.wrapContentHeight(),
            horizontalAlignment = Alignment.End
        ) {
            //Year
            item.date.year?.let {
                Text(
                    text = it.toString(),
                    style = TextStyle(
                        fontSize = 9.sp,
                        textAlign = TextAlign.End,
                        color = GlanceTheme.colors.onSurface
                    )
                )
            }
            //Date
            Text(
                text = item.date.dateText,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 12.sp
                )
            )
            //Time
            if (item.date.timeText.isNotBlank()) {
                Text(
                    text = item.date.timeText,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 9.sp
                    )
                )
            }
            //Number
            val number = item.number
            if (!number.isNullOrBlank()) {
                Text(
                    text = number.trim(),
                    style = TextStyle(
                        fontSize = 8.sp,
                        color = GlanceTheme.colors.onSurface
                    )
                )
            }
        }

        if (viewMode >= ViewMode.Medium) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .padding(horizontal = 8.dp)
            ) {
                var linesCount = 0
                //Category or transfer
                val paymentSourceText = getSourceString(item)
                if (paymentSourceText.isNotBlank()) {
                    ++linesCount
                    Text(
                        modifier = GlanceModifier.wrapContentWidth(),
                        text = paymentSourceText,
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 14.sp,
                            color = GlanceTheme.colors.onSurface
                        )
                    )
                }
                val paymentDestText = getDestString(item)
                if (paymentDestText.isNotBlank()) {
                    ++linesCount
                    Text(
                        modifier = GlanceModifier.wrapContentWidth(),
                        text = paymentDestText,
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 14.sp,
                            color = GlanceTheme.colors.onSurface
                        )
                    )
                }
                //Receiver
                val receiverName = item.receiverName
                if (!receiverName.isNullOrBlank()) {
                    ++linesCount
                    Text(
                        modifier = GlanceModifier.wrapContentWidth(),
                        text = receiverName,
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlanceTheme.colors.onSurface
                        )
                    )
                }
                //Project
                val projectName = item.projectName
                if (!projectName.isNullOrBlank()) {
                    Text(
                        modifier = GlanceModifier.wrapContentWidth(),
                        text = projectName,
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 14.sp,
                            color = GlanceTheme.colors.onSurface
                        )
                    )
                }
                //Memo
                val memoText = item.memo ?: ""
                if (memoText.isNotBlank()) {
                    // If linesCount > 2 we can have memo below receiver/category and amount/account
                    Text(
                        modifier = GlanceModifier
                            .wrapContentWidth()
                            .padding(top = 2.dp),
                        text = memoText,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 10.sp
                        ),
                        maxLines = 3
                    )
                }
                // Tags
//            if (!item.tags.isNullOrEmpty()) {
//                Spacer(Modifier.size(4.dp))
//                FlowRow {
//                    item.tags.forEach {
//                        Text(
//                            modifier = GlanceModifier
//                                .padding(end = 4.dp)
//                                .background(
//                                    MaterialTheme.colorScheme.inverseOnSurface,
//                                    RoundedCornerShape(35)
//                                )
//                                .padding(horizontal = 4.dp),
//                            text = it,
//                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface)
//                        )
//                    }
//                }
//            }
            }
        }

        Column(
            modifier = if (viewMode >= ViewMode.Medium)
                GlanceModifier.wrapContentHeight().width(80.dp)
            else
                GlanceModifier.defaultWeight().width(80.dp).padding(start = 8.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = item.amount.text,
                style = TextStyle(
                    fontSize = 14.sp,
                    color = ColorProvider(
                        when (item.amount) {
                            is Amount.TransferAmount -> customColors.amountTransferColor
                            is Amount.IncomeAmount -> customColors.amountPositiveColor
                            else -> customColors.amountNegativeColor
                        }
                    )
                )
            )
            Text(
                text = item.accountName ?: "[unknown]",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 11.sp,
                    textAlign = TextAlign.End
                ),
                maxLines = 2
            )
        }
    }
}

@Composable
private fun getSourceString(item: TransactionUiModel.DataUiModel): String {
    val amount = item.amount
    if (amount is Amount.TransferAmount) {
        if (item.accountType == AccountType.Loan)
            return LocalContext.current.getString(
                if (amount.isIncome)
                    R.string.transfer_from_debt_to_account_positive
                else
                    R.string.transfer_from_debt_to_account_negative
            )
        else if (item.otherAccountType == AccountType.Loan)
            return LocalContext.current.getString(
                if (amount.isIncome)
                    R.string.transfer_from_account_to_debt_negative
                else
                    R.string.transfer_from_account_to_debt_positive
            )
        else
            return LocalContext.current.getString(
                if (!amount.isIncome) R.string.transfer_dest else R.string.transfer_source,
                item.otherAccountName ?: "<unknown>"
            )
    } else if (item.hasSplits)
        return LocalContext.current.getString(R.string.has_splits_text)
    else {
        val categoryName = item.categoryName
        if (!categoryName.isNullOrBlank()) return categoryName
    }
    return ""
}

@Composable
private fun getDestString(item: TransactionUiModel.DataUiModel): String {
    val amount = item.amount
    if (amount is Amount.TransferAmount) {
        return if (item.accountType == AccountType.Loan || item.otherAccountType == AccountType.Loan)
            LocalContext.current.getString(
                if (item.amount.value.isPositive)
                    R.string.transfer_source
                else
                    R.string.transfer_dest,
                item.otherAccountName ?: "<unknown>"
            )
        else
            LocalContext.current.getString(
                if (!amount.isIncome) R.string.transfer_source else R.string.transfer_dest,
                item.accountName ?: "<unknown>"
            )
    }
    return ""
}
