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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.R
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
    val topCategories by viewModel.topFrequentCategories.collectAsState(initial = emptyList<Category>().toImmutableList())
    val categories by viewModel.categories.collectAsState(initial = emptyList<CategoryWithLevel>().toImmutableList())
//    val accounts by viewModel.accounts.collectAsState(initial = emptyList<AccountWithCurrency>().toImmutableList())

    CategorySelectDialogContentInternal(
        topCategories = topCategories,
        categories = categories,
//        accounts = accounts,
        accounts = emptyList<AccountWithCurrency>().toImmutableList(),
        onQueryChange = { viewModel.setFilter(it) },
        onCategorySelected = onCategorySelected,
        onAccountSelected = onAccountSelected
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategorySelectDialogContentInternal(
    topCategories: ImmutableList<Category>,
    categories: ImmutableList<CategoryWithLevel>,
    accounts: ImmutableList<AccountWithCurrency>,
    onQueryChange: (String) -> Unit,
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
            onQueryChange = {
                searchQuery = it
                onQueryChange(it)
            },
            onSearch = {
                searchQuery = it
                onQueryChange(it)
            },
            active = false,
            onActiveChange = { },
            leadingIcon = { Icon(Icons.Default.Search, null) }
        ) { }

        Spacer(modifier = Modifier.size(16.dp))

        LazyColumn {
            items(
                items = topCategories,
                key = { "_${it.id}" }
            ) { item ->
                CategoryListItemComponent(
                    name = item.name,
                    isIncome = item.isIncome,
                    emphasize = true,
                    onClick = { onCategorySelected(item.id) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(
                items = categories,
                key = { it.id }
            ) { item ->
                CategoryListItemComponent(
                    name = item.name,
                    level = item.level,
                    isIncome = item.isIncome,
                    onClick = { onCategorySelected(item.id) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(
                items = accounts,
                key = { it.account.id }
            ) { item ->
                AccountListItemComponent(
                    item = item,
                    onClick = { onAccountSelected(item.account.id) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CategoryListItemComponent(
    modifier: Modifier = Modifier,
    name: String,
    level: Int = 0,
    isIncome: Boolean,
    emphasize: Boolean = false,
    onClick: () -> Unit
) {
    Row(modifier = modifier
        .clickable { onClick() }
        .padding(vertical = 12.dp)) {
        val fontSize = MaterialTheme.typography.bodyLarge.fontSize
        Text(
            modifier = Modifier.weight(1f),
            text = String.format(
                "%s%s",
                String(CharArray(level * 5)).replace('\u0000', ' '),
                name
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal,
            fontSize = if (emphasize) fontSize * 1.2 else fontSize
        )
        Text(
            text = stringResource(id = if (isIncome) R.string.category_type_income_short else R.string.category_type_expense_short),
            color = if (isIncome) customColors.amountPositiveColor else customColors.amountNegativeColor,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal,
            fontSize = if (emphasize) fontSize * 1.2 else fontSize
        )
    }
}

@Composable
private fun AccountListItemComponent(
    item: AccountWithCurrency,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clickable { onClick() }
            .padding(vertical = 16.dp)
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = stringResource(id = R.string.category_transfer, item.account.name),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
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

@PreviewLightDark
@Composable
private fun PreviewCategorySelectDialogContentInternal() {
    AppTheme {
        CategorySelectDialogContentInternal(
            topCategories = listOf(
                Category("Food", false)
            ).toImmutableList(),
            categories = listOf(
                CategoryWithLevel().apply {
                    id = UUID.randomUUID()
                    name = "Salary"
                    isIncome = true
                    level = 0
                },
                CategoryWithLevel().apply {
                    id = UUID.randomUUID()
                    name = "Home"
                    isIncome = false
                    level = 0
                },
                CategoryWithLevel().apply {
                    id = UUID.randomUUID()
                    name = "Furniture"
                    isIncome = false
                    level = 1
                },
                CategoryWithLevel().apply {
                    id = UUID.randomUUID()
                    name = "Fees"
                    isIncome = false
                    level = 0
                }
            ).toImmutableList(),
            accounts = listOf(
                AccountWithCurrency().apply {
                    account = Account(
                        id = UUID.randomUUID(),
                        name = "Bank account",
                        balance = BigDecimal(144.2)
                    )
                    currency = Currency(suffix = "$", isPrefix = true)
                },
                AccountWithCurrency().apply {
                    account = Account(
                        id = UUID.randomUUID(),
                        name = "Credit card",
                        balance = BigDecimal(-504.2)
                    )
                    currency = Currency(suffix = "$", isPrefix = true)
                }
            ).toImmutableList(),
            onQueryChange = {},
            onCategorySelected = {},
            onAccountSelected = {}
        )
    }
}
