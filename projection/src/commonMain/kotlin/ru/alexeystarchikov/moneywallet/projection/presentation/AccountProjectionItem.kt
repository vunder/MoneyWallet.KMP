package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.transactions_kit.generated.resources.Res
import moneywallet.transactions_kit.generated.resources.has_splits_text
import moneywallet.transactions_kit.generated.resources.transfer_dest
import moneywallet.transactions_kit.generated.resources.transfer_from_account_to_debt_negative
import moneywallet.transactions_kit.generated.resources.transfer_from_account_to_debt_positive
import moneywallet.transactions_kit.generated.resources.transfer_from_debt_to_account_negative
import moneywallet.transactions_kit.generated.resources.transfer_from_debt_to_account_positive
import moneywallet.transactions_kit.generated.resources.transfer_source
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionUiModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountProjectionItem(
    modifier: Modifier = Modifier,
    item: ProjectionUiModel
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .then(modifier)
    ) {

        Column(
            modifier = Modifier
                .fillMaxHeight(),
            horizontalAlignment = Alignment.End
        ) {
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
            //Time
            if (item.date.timeText.isNotBlank()) {
                Text(
                    text = item.date.timeText,
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    fontSize = 9.sp,
                    lineHeight = 11.sp
                )
            }
            //Number
            if (!item.number.isNullOrBlank())
                Text(
                    text = item.number.trim(),
                    fontSize = 8.sp,
                    lineHeight = 8.sp,
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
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
                    lineHeight = 16.sp,
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                )
            val paymentDestText = getDestString(item)
            if (paymentDestText.isNotBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = paymentDestText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                )
            //Receiver
            if (!item.receiverName.isNullOrBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = item.receiverName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                )
            //Project
            if (!item.projectName.isNullOrBlank())
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = item.projectName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                )
            //Memo
            val memoText = item.memo ?: ""
            if (memoText.isNotBlank())
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    text = memoText,
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    fontSize = 10.sp,
                    lineHeight = 12.sp
                )
            // Tags
            if (!item.tags.isNullOrEmpty()) {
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
            modifier = Modifier
                .fillMaxHeight(),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = item.amount.text,
                fontSize = 14.sp,
                lineHeight = 16.sp,
            )
            Text(
                text = item.accountName ?: "[unknown]",
                fontSize = 11.sp,
                lineHeight = 13.sp,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = item.balanceAfter.text,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun getSourceString(item: ProjectionUiModel): String {
    if (item.amount is Amount.TransferAmount) {
        if (item.accountType == AccountType.Loan)
            return stringResource(
                if (item.amount.isIncome)
                    Res.string.transfer_from_debt_to_account_positive
                else
                    Res.string.transfer_from_debt_to_account_negative
            )
        else if (item.otherAccountType == AccountType.Loan)
            return stringResource(
                if (item.amount.isIncome)
                    Res.string.transfer_from_account_to_debt_positive
                else
                    Res.string.transfer_from_account_to_debt_negative
            )
        else
            return stringResource(
                if (!item.amount.isIncome)
                    Res.string.transfer_dest
                else
                    Res.string.transfer_source,
                item.otherAccountName ?: "<unknown>"
            )
    } else if (item.hasSplits)
        return stringResource(Res.string.has_splits_text)
    else if (!item.categoryName.isNullOrBlank())
        return item.categoryName
    else
        return ""
}

@Composable
private fun getDestString(item: ProjectionUiModel): String {
    if (item.amount is Amount.TransferAmount) {
        return if (item.accountType == AccountType.Loan)
            "[${item.accountName ?: "<unknown>"}]"
        else if (item.otherAccountType == AccountType.Loan)
            "[${item.otherAccountName ?: "<unknown>"}]"
        else
            stringResource(
                if (!item.amount.isIncome)
                    Res.string.transfer_source
                else
                    Res.string.transfer_dest,
                item.accountName ?: "<unknown>"
            )
    }
    return ""
}

@Preview(heightDp = 110)
@Composable
private fun PreviewAccountProjectionItem() {
    AppTheme {
        AccountProjectionItem(
            item = ProjectionUiModel(
                amount = Amount.ExpenseAmount("$-532.12", BigDecimal.ZERO),
                memo = "Some new clothes",
                date = TransactionDate(
                    year = 2022,
                    dateText = "15.10",
                    timeText = "15:23",
                    value = currentLocalDateTime()
                ),
                hasLocation = true,
                hasImages = true,
                isConfirmed = true,
                accountName = "Test account",
                receiverName = "C&A",
                categoryName = "Clothes",
                projectName = "Wife",
                balanceAfter = Amount.ExpenseAmount("$-532.12", BigDecimal.ZERO),
            )
        )
    }
}
