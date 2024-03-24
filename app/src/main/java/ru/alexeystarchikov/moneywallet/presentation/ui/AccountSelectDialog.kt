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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.math.BigDecimal
import java.util.UUID

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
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

    AlertDialog(onDismissRequest = onDismiss) {
        Card {
            var searchFieldFocused by remember { mutableStateOf(false) }
            LazyColumn(
//                state = rememberLazyListState(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .onFocusChanged { searchFieldFocused = it.hasFocus }
            ) {
                stickyHeader {
                    TextField(
                        modifier = Modifier.fillMaxWidth(),//.background(Color.White),
                        value = searchPattern,
                        onValueChange = { searchPattern = it },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            if (searchFieldFocused)
                                IconButton(onClick = { searchPattern = "" }) {
                                    Icon(Icons.Default.Clear, null)
                                }
                        },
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
}

@Preview
@Composable
private fun PreviewAccountSelectDialog() {
    AppTheme {
        AccountSelectDialog(
            accounts = MutableList(150) { index ->
                AccountWithCurrency().apply {
                    account = Account(
                        name = "My account ${index + 1}",
                        balance = BigDecimal(10000 + Math.random() * 10000),
                        id = UUID.randomUUID()
                    )
                    currency = Currency(suffix = "p.")
                }
            },
            onSelect = {},
            onDismiss = {}
        )
    }
}
