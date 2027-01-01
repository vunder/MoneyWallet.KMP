package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_available
import moneywallet.composeapp.generated.resources.account_closed
import moneywallet.composeapp.generated.resources.account_credit_used
import moneywallet.composeapp.generated.resources.account_loan_owes_you
import moneywallet.composeapp.generated.resources.account_loan_you_owe
import moneywallet.composeapp.generated.resources.account_not_in_total
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.accounts.presentation.getAccountTypeText
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountRowUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.math.roundToInt
import kotlin.uuid.Uuid

private val IconSize = 40.dp
private val IconSpacing = 12.dp

internal val AccountRowPadding = 16.dp

/** Where the texts of [AccountRow] start; dividers between rows start there too */
internal val AccountRowTextStart = AccountRowPadding + IconSize + IconSpacing

/**
 * One account of any type. Not clickable without [onClick].
 * [isSelected]: it is open next to the list. [isCompact]: the amount goes under the name, for very narrow lists.
 */
@Composable
fun AccountRow(
    row: AccountRowUiModel,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isCompact: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    endPadding: Dp = AccountRowPadding,
    sharedModifiers: AccountSharedModifiers = AccountSharedModifiers.None
) {
    val account = row.account
    val creditUsage = (account as? AccountUiModel.CreditCardAccountUiModel)?.creditUsage
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                // Other rows have no "not selected" state: it is noise for screen readers
                if (isSelected) Modifier
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .semantics { selected = true }
                else Modifier
            )
            .then(
                if (onClick != null) Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                else Modifier
            )
            .heightIn(min = 64.dp)
            .padding(start = AccountRowPadding, end = endPadding, top = 10.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(IconSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AccountIconTile(account, sharedModifiers.icon)
        Column(Modifier.weight(1f)) {
            Text(
                modifier = sharedModifiers.name,
                text = account.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (creditUsage != null)
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    progress = { creditUsage.coerceIn(0f, 1f) },
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
            SecondaryText(row.subtitle(), maxLines = 2)
            if (isCompact) Amounts(row, creditUsage, sharedModifiers.balance, Alignment.Start)
        }
        if (!isCompact) Amounts(row, creditUsage, sharedModifiers.balance, Alignment.End)
    }
}

@Composable
private fun Amounts(
    row: AccountRowUiModel,
    creditUsage: Float?,
    balanceModifier: Modifier,
    alignment: Alignment.Horizontal
) {
    val balance = row.account.balance
    Column(horizontalAlignment = alignment) {
        Text(
            modifier = balanceModifier,
            text = balance.text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = amountColor(balance),
            maxLines = 1
        )
        row.approximateBalance?.let { SecondaryText("≈ $it") }
        creditUsage?.let {
            SecondaryText(stringResource(Res.string.account_credit_used, (it * 100).roundToInt()))
        }
    }
}

/** Balance colour, the same as on the dashboard */
@Composable
internal fun amountColor(balance: AccountBalance) =
    if (balance.isNegative) customColors.dashboardAmountNegativeColor else MaterialTheme.colorScheme.onSurface

@Composable
private fun SecondaryText(text: String, maxLines: Int = 1) = Text(
    text = text,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis
)

@Composable
private fun AccountRowUiModel.subtitle(): String = buildList {
    when (val item = account) {
        is AccountUiModel.CreditCardAccountUiModel ->
            add(
                if (item.creditUsage != null) stringResource(Res.string.account_available, item.available.text)
                else getAccountTypeText(item.type)
            )

        is AccountUiModel.DebitCardAccountUiModel -> {
            add(getAccountTypeText(item.type))
            // Only cards with an overdraft have it
            if (item.available != AccountBalance.ZERO)
                add(stringResource(Res.string.account_available, item.available.text))
        }

        is AccountUiModel.LoanAccountUiModel -> add(
            when (item.owe) {
                true -> stringResource(Res.string.account_loan_owes_you)
                false -> stringResource(Res.string.account_loan_you_owe)
                null -> getAccountTypeText(item.type)
            }
        )

        else -> add(getAccountTypeText(item.type))
    }
    if (!account.isOpen) add(stringResource(Res.string.account_closed))
    if (!isInTotal) add(stringResource(Res.string.account_not_in_total))
}.joinToString(" · ")

/** Custom account image, or the account type icon on a tile */
@Composable
private fun AccountIconTile(account: AccountUiModel, modifier: Modifier) {
    val hasImage = account.image?.isNotEmpty() == true
    Box(
        modifier = modifier
            .size(IconSize)
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (hasImage) Modifier
                else Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ),
        contentAlignment = Alignment.Center
    ) {
        AccountImage(account, dbSize = if (hasImage) 40 else 24)
    }
}

@Preview
@Composable
private fun PreviewAccountRows() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        Column {
            previewAccountRows.forEach { AccountRow(it) }
        }
    }
}

internal val previewAccountRows = listOf(
    AccountRowUiModel(
        AccountUiModel.DebitCardAccountUiModel(
            id = Uuid.new(),
            name = "Checking",
            balance = AccountBalance(BigDecimal.fromInt(25850), "$25,850")
        )
    ),
    AccountRowUiModel(
        AccountUiModel.CreditCardAccountUiModel(
            id = Uuid.new(),
            name = "Credit card",
            balance = AccountBalance(BigDecimal.fromInt(-447), "-$447.18"),
            available = AccountBalance(BigDecimal.fromInt(4552), "$4,552.82"),
            creditUsage = .09f
        )
    ),
    AccountRowUiModel(
        AccountUiModel.GenericAccountUiModel(
            id = Uuid.new(),
            name = "Piggy bank",
            type = AccountType.Cash,
            balance = AccountBalance(BigDecimal.fromInt(250), "$250")
        ),
        isInTotal = false
    ),
    AccountRowUiModel(
        AccountUiModel.LoanAccountUiModel(
            id = Uuid.new(),
            name = "Loan to a friend",
            balance = AccountBalance(BigDecimal.fromInt(219), "£219.95"),
            owe = true
        ),
        approximateBalance = "$285.94"
    )
)
