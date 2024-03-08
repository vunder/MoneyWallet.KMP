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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.math.BigDecimal
import java.util.UUID

@Composable
 fun CategorySelectDialogContent(
    viewModel: CategorySelectViewModel,
    onCategorySelected: (UUID) -> Unit,
    onAccountSelected: (UUID) -> Unit
) {
    val categories by viewModel.categories.collectAsState(initial = emptyList<CategoryWithLevel>().toImmutableList())
    val accounts by viewModel.accounts.collectAsState(initial = emptyList<AccountWithCurrency>().toImmutableList())

    CategorySelectDialogContentInternal(
        categories = categories,
        accounts = accounts,
        onCategorySelected = onCategorySelected,
        onAccountSelected = onAccountSelected
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategorySelectDialogContentInternal(
    categories: ImmutableList<CategoryWithLevel>,
    accounts: ImmutableList<AccountWithCurrency>,
    onCategorySelected: (UUID) -> Unit,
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

        val filteredCategories = remember(searchQuery, categories) {
            categories.filter {
                searchQuery.isBlank() or it.name.contains(
                    searchQuery.trim(),
                    true
                )
            }
        }
        val filteredAccounts = remember(searchQuery, accounts) {
            accounts.filter {
                searchQuery.isBlank() or it.account.name.contains(
                    searchQuery.trim(),
                    true
                )
            }
        }
        LazyColumn {
            items(
                items = filteredAccounts,
                key = { it.account.id }
            ) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAccountSelected(item.account.id) }
                        .padding(vertical = 16.dp)
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = item.account.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.currency.amountToText(item.account.balance ?: BigDecimal.ZERO),
                        textAlign = TextAlign.End,
                        color = when {
                            item.account.balance == null -> customColors.accountNegativeBalanceColor
                            item.account.balance!! > BigDecimal.ZERO -> customColors.accountPositiveBalanceColor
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
private fun PreviewCategorySelectDialogContentInternal() {
    AppTheme {
        CategorySelectDialogContentInternal(
            categories = emptyList<CategoryWithLevel>().toImmutableList(),
            accounts = listOf(
                AccountWithCurrency().apply {
                    account = Account(
                        id = UUID.randomUUID(),
                        name = "Bank account",
                        balance = BigDecimal(144.2)
                    )
                    currency = Currency(suffix = "$", isPrefix = true)
                }).toImmutableList(),
            onCategorySelected = {},
            onAccountSelected = {}
        )
    }
}
