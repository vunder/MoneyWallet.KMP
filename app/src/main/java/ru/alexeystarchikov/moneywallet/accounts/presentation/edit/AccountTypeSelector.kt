package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun AccountTypeSelector(
    value: AccountType,
    onValueChanged: (AccountType) ->Unit
) {
    var dropDownMenu by remember { mutableStateOf(false) }
    val localContext = LocalContext.current
    val items = remember {
        mapOf(
            AccountType.Cash to localContext.getString(R.string.budget_type_weekly),
            AccountType.BankAccount to localContext.getString(R.string.account_type_bankaccount),
            AccountType.DebitCard to localContext.getString(R.string.account_type_debitcard),
            AccountType.CreditCard to localContext.getString(R.string.account_type_creditcard),
            AccountType.Credit to localContext.getString(R.string.account_type_credit),
            AccountType.Investments to localContext.getString(R.string.account_type_investments),
            AccountType.Loan to localContext.getString(R.string.account_type_loan),
            AccountType.Deposit to localContext.getString(R.string.account_type_deposit),
            AccountType.Other to localContext.getString(R.string.account_type_other),
        )
    }
    Column {
        Text(
            stringResource(id = R.string.account_edit_type),
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { dropDownMenu = true }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = items[value] ?: "",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp
            )
            Icon(
                Icons.Default.ArrowDropDown,
                null,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        DropdownMenu(expanded = dropDownMenu, onDismissRequest = { dropDownMenu = false }) {
            items.forEach {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = it.value,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        dropDownMenu = false
                        onValueChanged(it.key)
                    }
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewAccountTypeSelector() {
    AppTheme {
        AccountTypeSelector(
            value = AccountType.Loan,
            onValueChanged = {}
        )
    }
}
