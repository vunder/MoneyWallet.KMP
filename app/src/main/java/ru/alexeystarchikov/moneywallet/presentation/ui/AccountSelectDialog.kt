package ru.alexeystarchikov.moneywallet.presentation.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.maxkeppeker.sheets.core.models.base.rememberUseCaseState
import com.maxkeppeker.sheets.core.views.base.DialogBase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.math.BigDecimal
import java.util.UUID

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AccountSelectDialog(
    accounts: List<AccountWithCurrency>,
    onSelect: (AccountWithCurrency) -> Unit,
    onDismiss: () -> Unit
) {
    var searchPattern by remember { mutableStateOf("") }
    val filteredAccounts = remember(searchPattern) {
        accounts.filter { it.account.name.contains(searchPattern, ignoreCase = true) }
    }

    val state = rememberUseCaseState(embedded = false, visible = true, onDismissRequest = {onDismiss()})
    DialogBase(state = state) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            stickyHeader {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = searchPattern,
                    onValueChange = { searchPattern = it },
                    leadingIcon = { Icon(Icons.Default.Search, null) }
                )
            }
            item {
                Spacer(modifier = Modifier.size(8.dp))
            }
            items(count = filteredAccounts.size, key = { filteredAccounts[it].account.id }) {
                val item = filteredAccounts[it]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            state.finish()
                            onSelect(item)
                        }
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.account.name,
                        textAlign = TextAlign.Start
                    )
                    Text(
                        text = item.currency.amountToText(item.account.balance),
                        textAlign = TextAlign.End
                    )
                }
//                if (it < filteredAccounts.size - 1)
//                    Spacer(modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Preview
@Composable
private fun PreviewAccountSelectDialog() {
    AppTheme {
        AccountSelectDialog(
            accounts = listOf(
                AccountWithCurrency().apply {
                    account = Account(name = "My account", balance = BigDecimal(103.2), id = UUID.randomUUID())
                    currency = Currency(suffix = "p.")
                },
                AccountWithCurrency().apply {
                    account = Account(name = "My account", balance = BigDecimal(103.2), id = UUID.randomUUID())
                    currency = Currency(suffix = "p.")
                },
                AccountWithCurrency().apply {
                    account = Account(name = "My account", balance = BigDecimal(103.2), id = UUID.randomUUID())
                    currency = Currency(suffix = "p.")
                }
            ),
            onSelect = {},
            onDismiss = {}
        )
    }
}
