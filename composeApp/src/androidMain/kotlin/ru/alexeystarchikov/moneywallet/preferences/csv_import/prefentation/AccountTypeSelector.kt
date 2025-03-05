package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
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
            AccountType.Cash to R.string.account_type_cash,
            AccountType.BankAccount to R.string.account_type_bankaccount,
            AccountType.DebitCard to R.string.account_type_debitcard,
            AccountType.CreditCard to R.string.account_type_creditcard,
            AccountType.Credit to R.string.account_type_credit,
            AccountType.Investments to R.string.account_type_investments,
            AccountType.Loan to R.string.account_type_loan,
            AccountType.Deposit to R.string.account_type_deposit,
            AccountType.Other to R.string.account_type_other
        )
    }
    Column {
        Text(
            text = stringResource(id = R.string.account_edit_type),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodySmall
        )
        Row(
            modifier = Modifier
                .clickable { dropDownMenu = true },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(id = titles[value]!!),
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                Icons.Default.ArrowDropDown,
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
                            text = stringResource(id = titles[it]!!),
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

@PreviewLightDark
@Composable
private fun PreviewAccountTypeSelector() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountTypeSelector(AccountType.Investments) {}
    }
}
