package ru.alexeystarchikov.moneywallet.accounts.presentation.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_attach_file_24
import moneywallet.composeapp.generated.resources.baseline_check_circle_24
import moneywallet.composeapp.generated.resources.baseline_my_location_24
import moneywallet.composeapp.generated.resources.ic_arrow_expense_24dp
import moneywallet.composeapp.generated.resources.ic_arrow_income_24dp
import moneywallet.composeapp.generated.resources.ic_arrow_transfer_24dp
import moneywallet.composeapp.generated.resources.ic_confirmed_black_24dp
import moneywallet.transactions_kit.generated.resources.has_splits_text
import moneywallet.transactions_kit.generated.resources.transfer_dest
import moneywallet.transactions_kit.generated.resources.transfer_from_account_to_debt_negative
import moneywallet.transactions_kit.generated.resources.transfer_from_account_to_debt_positive
import moneywallet.transactions_kit.generated.resources.transfer_from_debt_to_account_negative
import moneywallet.transactions_kit.generated.resources.transfer_from_debt_to_account_positive
import moneywallet.transactions_kit.generated.resources.transfer_source
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountTransactionUiModel
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.Tag
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

@Composable
fun AccountTransactionListItem(
    item: AccountTransactionUiModel.DataUiModel,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    isSelected: () -> Boolean = { false }
) {
    val selected = isSelected()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .semantics { this.selected = selected }
            .padding(vertical = 10.dp)
            .then(modifier)
    ) {
        AnimatedVisibility(visible = selected) {
            Icon(
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .padding(end = 8.dp),
                painter = painterResource(Res.drawable.baseline_check_circle_24),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Box(
            modifier = Modifier
                .padding(top = 2.dp, end = 10.dp, start = 0.dp),
        ) {
            //Income or Expense
            val amountKey = remember(item.amount) {
                when (item.amount) {
                    is Amount.TransferAmount -> 0
                    is Amount.IncomeAmount -> 1
                    else -> 2
                }
            }

            DrawableResource(
                modifier = Modifier
                    .size(14.dp)
                    .offset(x = 4.dp, y = 10.dp),
                drawableRes = when (amountKey) {
                    0 -> Res.drawable.ic_arrow_transfer_24dp
                    1 -> Res.drawable.ic_arrow_income_24dp
                    else -> Res.drawable.ic_arrow_expense_24dp
                },
                tint = when (amountKey) {
                    0 -> customColors.amountTransferColor
                    1 -> customColors.amountPositiveColor
                    else -> customColors.amountNegativeColor
                }
            )
            //Location
            if (item.hasLocation)
                Icon(
                    modifier = Modifier
                        .size(9.dp)
                        .offset(y = 20.dp),
                    painter = painterResource(Res.drawable.baseline_my_location_24),
                    tint = MaterialTheme.colorScheme.onSurface,
                    contentDescription = null
                )
            //Images
            if (item.hasImages)
                Icon(
                    modifier = Modifier
                        .size(10.dp)
                        .offset(y = 1.dp),
                    painter = painterResource(Res.drawable.baseline_attach_file_24),
                    tint = MaterialTheme.colorScheme.onSurface,
                    contentDescription = null
                )
            //Confirmation
            if (item.isConfirmed)
                DrawableResource(
                    modifier = Modifier
                        .size(10.dp)
                        .offset(x = 12.dp, y = 16.dp),
                    drawableRes = Res.drawable.ic_confirmed_black_24dp,
                    tint = MaterialTheme.colorScheme.onSurface
                )
        }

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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    item.tags.forEach {
                        Tag(it)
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
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = when (item.amount) {
                        is Amount.TransferAmount -> customColors.amountTransferColor
                        is Amount.IncomeAmount -> customColors.amountPositiveColor
                        else -> customColors.amountNegativeColor
                    }
                )
            )
            item.balance?.let {
                Text(
                    text = it.text,
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (it.value < BigDecimal.ZERO && it.value.abs().toDouble() > 1e-6)
                            customColors.accountNegativeBalanceColor
                        else
                            customColors.accountPositiveBalanceColor
                    ),
                )
            }
        }
    }
}

@Composable
private fun getSourceString(item: AccountTransactionUiModel.DataUiModel): String {
    if (item.amount is Amount.TransferAmount) {
        if (item.accountType == AccountType.Loan)
            return stringResource(
                if (item.amount.isIncome)
                    moneywallet.transactions_kit.generated.resources.Res.string.transfer_from_debt_to_account_positive
                else
                    moneywallet.transactions_kit.generated.resources.Res.string.transfer_from_debt_to_account_negative
            )
        else if (item.otherAccountType == AccountType.Loan)
            return stringResource(
                if (item.amount.isIncome)
                    moneywallet.transactions_kit.generated.resources.Res.string.transfer_from_account_to_debt_negative
                else
                    moneywallet.transactions_kit.generated.resources.Res.string.transfer_from_account_to_debt_positive
            )
        else
            return stringResource(
                if (!item.amount.isIncome)
                    moneywallet.transactions_kit.generated.resources.Res.string.transfer_dest
                else
                    moneywallet.transactions_kit.generated.resources.Res.string.transfer_source,
                item.otherAccountName ?: "<unknown>"
            )
    } else if (item.hasSplits)
        return stringResource(moneywallet.transactions_kit.generated.resources.Res.string.has_splits_text)
    else if (!item.categoryName.isNullOrBlank())
        return item.categoryName
    else
        return ""
}

@Composable
private fun getDestString(item: AccountTransactionUiModel.DataUiModel): String {
    if (item.amount is Amount.TransferAmount) {
        return if (item.accountType == AccountType.Loan || item.otherAccountType == AccountType.Loan)
            stringResource(
                if (item.amount.isIncome)
                    moneywallet.transactions_kit.generated.resources.Res.string.transfer_source
                else
                    moneywallet.transactions_kit.generated.resources.Res.string.transfer_dest,
                item.otherAccountName ?: "<unknown>"
            )
        else
            stringResource(
                if (item.amount.isIncome)
                    moneywallet.transactions_kit.generated.resources.Res.string.transfer_dest
                else
                    moneywallet.transactions_kit.generated.resources.Res.string.transfer_source,
                item.accountName ?: "<unknown>"
            )
    }
    return ""
}

@Preview(heightDp = 70)
@Composable
private fun PreviewIncome() {
    AccountTransactionListItem(
        AccountTransactionUiModel.DataUiModel(
            amount = Amount.IncomeAmount("$136543.89", BigDecimal.ZERO),
            memo = "Monthly salary for Nov 2023",
            isConfirmed = true,
            accountName = "CitiBank",
            categoryName = "Incomes:Salary",
            projectName = "Work",
            balance = AccountBalance(BigDecimal.TEN, "$123.45")
        ),
        onClick = {}
    )
}

@Preview(heightDp = 70)
@Composable
private fun PreviewNegativeAccountBalance() {
    AccountTransactionListItem(
        AccountTransactionUiModel.DataUiModel(
            amount = Amount.IncomeAmount("$136543.89", BigDecimal.ZERO),
            isConfirmed = true,
            accountName = "Raif",
            categoryName = "Fees:Gas",
            balance = AccountBalance(BigDecimal.TEN.negate(), "$-123.45")
        ),
        onClick = {}
    )
}

@Preview(heightDp = 70)
@Composable
private fun PreviewZeroAccountBalance() {
    AccountTransactionListItem(
        AccountTransactionUiModel.DataUiModel(
            amount = Amount.IncomeAmount("$136543.89", BigDecimal.ZERO),
            isConfirmed = true,
            accountName = "Raif",
            categoryName = "Fees:Gas",
            balance = AccountBalance.ZERO
        ),
        onClick = {}
    )
}

@Preview(heightDp = 80)
@Composable
private fun PreviewExpense() {
    AccountTransactionListItem(
        AccountTransactionUiModel.DataUiModel(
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
            balance = AccountBalance(BigDecimal.TEN, "$123.45")
        )
    )
}

@Preview(heightDp = 100)
@Composable
private fun PreviewTransfer() {
    AccountTransactionListItem(
        AccountTransactionUiModel.DataUiModel(
            amount = Amount.TransferAmount("$-532.12", BigDecimal.ZERO, false),
            memo = "Some new clothes",
            hasLocation = true,
            hasImages = true,
            accountName = "Test account",
            receiverName = "C&A",
            categoryName = "Clothes",
            projectName = "Wife",
            otherAccountName = "Bank Account",
            otherAccountType = AccountType.BankAccount,
            balance = AccountBalance(BigDecimal.TEN, "$123.45")
        )
    )
}

@Preview(heightDp = 70)
@Composable
private fun PreviewIncomeSelected() {
    AccountTransactionListItem(
        AccountTransactionUiModel.DataUiModel(
            amount = Amount.IncomeAmount("$136543.89", BigDecimal.ZERO),
            memo = "Monthly salary for Nov 2023",
            isConfirmed = true,
            accountName = "CitiBank",
            categoryName = "Incomes:Salary",
            projectName = "Work",
            balance = AccountBalance(BigDecimal.TEN, "$123.45")
        ),
        isSelected = { true }
    )
}

@Preview(heightDp = 90)
@Composable
private fun PreviewTags() {
    AccountTransactionListItem(
        AccountTransactionUiModel.DataUiModel(
            amount = Amount.IncomeAmount("$136543.89", BigDecimal.ZERO),
            memo = "Monthly salary for Nov 2023",
            isConfirmed = true,
            accountName = "CitiBank",
            categoryName = "Incomes:Salary",
            projectName = "Work",
            tags = listOf("foo", "Goo", "boo-moo"),
            balance = AccountBalance(BigDecimal.TEN, "$123.45")
        )
    )
}

@Preview(heightDp = 90)
@Composable
private fun PreviewBorrowFromLoanAccount() {
    AccountTransactionListItem(
        AccountTransactionUiModel.DataUiModel(
            amount = Amount.TransferAmount("-$100", BigDecimal.fromInt(-100), false),
            balance = AccountBalance(BigDecimal.TEN, "$123.45"),
            accountType = AccountType.Loan,
            otherAccountName = "My Cash"
        )
    )
}

@Preview(heightDp = 90)
@Composable
private fun PreviewRepayToLoanAccount() {
    AccountTransactionListItem(
        AccountTransactionUiModel.DataUiModel(
            amount = Amount.TransferAmount("$100", BigDecimal.fromInt(100), true),
            balance = AccountBalance(BigDecimal.TEN, "$123.45"),
            accountType = AccountType.Loan,
            otherAccountName = "My Cash"
        )
    )
}

@Preview(heightDp = 90)
@Composable
private fun PreviewBorrowToAccount() {
    AccountTransactionListItem(
        AccountTransactionUiModel.DataUiModel(
            amount = Amount.TransferAmount("$100", BigDecimal.fromInt(100), true),
            balance = AccountBalance(BigDecimal.TEN, "$123.45"),
            accountType = AccountType.Cash,
            otherAccountType = AccountType.Loan,
            otherAccountName = "Loan"
        )
    )
}

@Preview(heightDp = 90)
@Composable
private fun PreviewRepayFromAccount() {
    AccountTransactionListItem(
        AccountTransactionUiModel.DataUiModel(
            amount = Amount.TransferAmount("-$100", BigDecimal.fromInt(-100), false),
            isConfirmed = true,
            balance = AccountBalance(BigDecimal.TEN, "$123.45"),
            accountType = AccountType.Cash,
            otherAccountType = AccountType.Loan,
            otherAccountName = "Loan"
        )
    )
}
