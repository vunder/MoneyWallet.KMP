package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_edit_type
import moneywallet.composeapp.generated.resources.account_type_bankaccount
import moneywallet.composeapp.generated.resources.account_type_cash
import moneywallet.composeapp.generated.resources.account_type_credit
import moneywallet.composeapp.generated.resources.account_type_creditcard
import moneywallet.composeapp.generated.resources.account_type_debitcard
import moneywallet.composeapp.generated.resources.account_type_deposit
import moneywallet.composeapp.generated.resources.account_type_investments
import moneywallet.composeapp.generated.resources.account_type_loan
import moneywallet.composeapp.generated.resources.account_type_other
import moneywallet.composeapp.generated.resources.baseline_arrow_drop_down_24
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun AccountTypeSelector(
    value: AccountType,
    onChange: (AccountType) -> Unit
) {
    var dropDownMenu by remember { mutableStateOf(false) }
    val titles = remember {
        mapOf(
            AccountType.Cash to Res.string.account_type_cash,
            AccountType.BankAccount to Res.string.account_type_bankaccount,
            AccountType.DebitCard to Res.string.account_type_debitcard,
            AccountType.CreditCard to Res.string.account_type_creditcard,
            AccountType.Credit to Res.string.account_type_credit,
            AccountType.Investments to Res.string.account_type_investments,
            AccountType.Loan to Res.string.account_type_loan,
            AccountType.Deposit to Res.string.account_type_deposit,
            AccountType.Other to Res.string.account_type_other
        )
    }
    Column {
        Text(
            text = stringResource(Res.string.account_edit_type),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodySmall
        )
        Row(
            modifier = Modifier
                .clickable { dropDownMenu = true },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(titles[value]!!),
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                painterResource(Res.drawable.baseline_arrow_drop_down_24),
                null,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        DropdownMenu(
            expanded = dropDownMenu,
            onDismissRequest = { dropDownMenu = false }
        ) {
            AccountType.entries.forEach {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(titles[it]!!),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        dropDownMenu = false
                        onChange(it)
                    }
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewAccountTypeSelector() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountTypeSelector(AccountType.Investments) {}
    }
}
