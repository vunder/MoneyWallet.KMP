package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.math.BigDecimal
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSelectDialogContent(
    accounts: ImmutableList<AccountUiModel>,
    onAccountSelected: (UUID) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        var searchQuery by remember { mutableStateOf("") }
        SearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            onSearch = { searchQuery = it },
            active = false,
            onActiveChange = { },
            leadingIcon = { Icon(Icons.Default.Search, null) }
        ) { }

        Spacer(modifier = Modifier.size(16.dp))

        val filteredAccounts = remember(searchQuery, accounts) {
            accounts.filter {
                searchQuery.isBlank() or it.name.contains(
                    searchQuery.trim(),
                    true
                )
            }
        }
        LazyColumn {
            items(
                items = filteredAccounts,
                key = { it.id }
            ) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAccountSelected(item.id) }
                        .padding(vertical = 16.dp)
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = item.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.balance.text,
                        textAlign = TextAlign.End,
                        color = when {
                            item.balance.value >= BigDecimal.ZERO -> customColors.accountPositiveBalanceColor
                            else -> customColors.accountNegativeBalanceColor
                        }
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewAccountSelectDialogContent() {
    AppTheme {
        AccountSelectDialogContent(
            accounts = listOf(
                AccountUiModel.GenericAccountUiModel(
                    id = UUID.randomUUID(),
                    name = "Bank account",
                    type = AccountType.BankAccount,
                    balance = AccountBalance(BigDecimal(144.2), "$144.2"),
                    currencyCode = "USD",
                    details = emptyList()
                ),
                AccountUiModel.GenericAccountUiModel(
                    id = UUID.randomUUID(),
                    name = "Cash",
                    type = AccountType.Cash,
                    balance = AccountBalance(BigDecimal.ZERO, "0p."),
                    currencyCode = "USD",
                    details = emptyList()
                ),
                AccountUiModel.GenericAccountUiModel(
                    id = UUID.randomUUID(),
                    name = "Credit Card",
                    type = AccountType.CreditCard,
                    balance = AccountBalance(BigDecimal(-29654.34), "-$29654.34"),
                    currencyCode = "USD",
                    details = emptyList()
                ),
            ).toImmutableList()
        ) {}
    }
}
