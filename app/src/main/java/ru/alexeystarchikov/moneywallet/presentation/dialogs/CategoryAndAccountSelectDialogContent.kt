package ru.alexeystarchikov.moneywallet.presentation.dialogs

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.math.BigDecimal
import java.util.UUID

@Composable
fun CategoryAndAccountSelectDialogContent(
    topCategories: ImmutableList<CategoryUiModel> = persistentListOf(),
    categories: ImmutableList<CategoryUiModel>,
    onFilterChange: (String) -> Unit,
    onCategorySelect: (CategoryUiModel) -> Unit,
    accounts: ImmutableList<AccountUiModel> = persistentListOf(),
    onAccountSelect: (AccountUiModel) -> Unit = {},
    searchActive: Boolean = false,
    selectedCategory: UUID? = null,
    selectedAccount: UUID? = null,
    onAddCategory: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        var searchQuery by rememberSaveable { mutableStateOf("") }
        val focusRequester = remember { FocusRequester() }
        var requireFocus by rememberSaveable { mutableStateOf(searchActive) }
        LaunchedEffect(Unit) {
            if (requireFocus) {
                focusRequester.requestFocus()
                requireFocus = false
            }
        }

        TextField(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                onFilterChange(it)
            },
            singleLine = true,
            placeholder = { Icon(Icons.Default.Search, null) },
            trailingIcon = if (onAddCategory != null)
                { -> IconButton(onAddCategory) { Icon(Icons.Default.Add, null) } }
            else
                null,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent
            )
        )

        Spacer(modifier = Modifier.size(16.dp))

        val lazyListState = rememberLazyListState()
        if (selectedCategory != null && selectedCategory.isNotEmpty()) {
            LaunchedEffect(categories) {
                if (categories.isNotEmpty() && topCategories.indexOfFirst { i -> i.id == selectedCategory } < 0) {
                    val index = categories.indexOfFirst { i -> i.id == selectedCategory }
                    if (index >= 0) {
                        lazyListState.scrollToItem(index + topCategories.size)
                    }
                }
            }
        } else if (selectedAccount != null && selectedAccount.isNotEmpty()) {
            LaunchedEffect(topCategories, categories, accounts) {
                if (accounts.isNotEmpty()) {
                    val index = accounts.indexOfFirst { i -> i.id == selectedAccount }
                    if (index >= 0) {
                        lazyListState.scrollToItem(index + topCategories.size + categories.size)
                    }
                }
            }
        }
        val filteredAccounts = remember(accounts, searchQuery) {
            accounts.filter { it.name.contains(searchQuery, ignoreCase = true) }.toImmutableList()
        }
        LazyColumn(state = lazyListState, modifier = Modifier.fillMaxWidth()) {
            items(items = topCategories) {
                CategoryItem(
                    modifier = Modifier.fillMaxWidth(),
                    name = it.name,
                    isIncome = it is CategoryUiModel.IncomeCategoryUiModel,
                    emphasize = true,
                    onClick = { onCategorySelect(it) }
                )
            }

            items(items = categories) {
                CategoryItem(
                    modifier = Modifier.fillMaxWidth(),
                    name = it.name,
                    isIncome = it is CategoryUiModel.IncomeCategoryUiModel,
                    emphasize = false,
                    onClick = { onCategorySelect(it) }
                )
            }

            items(items = filteredAccounts) {
                AccountItem(
                    modifier = Modifier.fillMaxWidth(),
                    name = it.name,
                    balance = it.balance.text,
                    positiveBalance = (it.balance.value == BigDecimal.ZERO
                            || it.balance.value.abs().toDouble() < 1e-6)
                            || it.balance.value > BigDecimal.ZERO,
                    onClick = { onAccountSelect(it) }
                )
            }
        }
    }
}

@Composable
private fun CategoryItem(
    modifier: Modifier,
    name: String,
    isIncome: Boolean,
    emphasize: Boolean,
    onClick: () -> Unit
) {
    Row(modifier = modifier
        .clickable { onClick() }
        .padding(vertical = 12.dp)) {
        val fontSize = MaterialTheme.typography.bodyMedium.fontSize
        Text(
            modifier = Modifier.weight(1f),
            text = name,
            maxLines = 1,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal,
                fontSize = if (emphasize) fontSize * 1.2 else fontSize
            )
        )
        Text(
            text = stringResource(id = if (isIncome) R.string.category_type_income_short else R.string.category_type_expense_short),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = if (isIncome) customColors.amountPositiveColor else customColors.amountNegativeColor,
                fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal,
                fontSize = if (emphasize) fontSize * 1.2 else fontSize
            )
        )
    }
}

@Composable
private fun AccountItem(
    modifier: Modifier,
    name: String,
    balance: String,
    positiveBalance: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clickable { onClick() }
            .padding(vertical = 16.dp)
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = stringResource(id = R.string.category_transfer, name),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            maxLines = 1
        )
        Text(
            text = balance,
            textAlign = TextAlign.End,
            color = if (positiveBalance) customColors.accountPositiveBalanceColor else customColors.accountNegativeBalanceColor
        )
    }
}

@Preview
@Composable
private fun PreviewCategoryAndAccountSelectDialogContent() {
    AppTheme {
        CategoryAndAccountSelectDialogContent(
            topCategories = persistentListOf(
                CategoryUiModel.ExpenseCategoryUiModel(UUID.randomUUID(), "Food", "", ""),
                CategoryUiModel.ExpenseCategoryUiModel(UUID.randomUUID(), "    Gas", "", ""),
                CategoryUiModel.IncomeCategoryUiModel(UUID.randomUUID(), "Salary", "", "")
            ),
            categories = persistentListOf(
                CategoryUiModel.ExpenseCategoryUiModel(UUID.randomUUID(), "Food", "", ""),
                CategoryUiModel.ExpenseCategoryUiModel(UUID.randomUUID(), "    Gas", "", ""),
                CategoryUiModel.IncomeCategoryUiModel(UUID.randomUUID(), "Salary", "", "")
            ),
            onFilterChange = {},
            accounts = persistentListOf(
                AccountUiModel.GenericAccountUiModel(
                    UUID.randomUUID(),
                    "Some account",
                    AccountType.BankAccount,
                    null,
                    AccountBalance.ZERO
                ),
                AccountUiModel.GenericAccountUiModel(
                    UUID.randomUUID(),
                    "My cash",
                    AccountType.Cash,
                    null,
                    AccountBalance.ZERO
                )
            ),
            onCategorySelect = {},
            onAccountSelect = {},
            searchActive = false,
            selectedCategory = null,
            selectedAccount = null
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewIncomeCategory() {
    AppTheme {
        CategoryItem(
            modifier = Modifier,
            name = "Salary",
            isIncome = true,
            emphasize = false,
            onClick = {})
    }
}

@PreviewLightDark
@Composable
private fun PreviewExpenseCategory() {
    AppTheme {
        CategoryItem(
            modifier = Modifier,
            name = "     Mobile phone",
            isIncome = false,
            emphasize = false,
            onClick = {})
    }
}

@PreviewLightDark
@Composable
private fun PreviewTopIncomeCategory() {
    AppTheme {
        CategoryItem(
            modifier = Modifier,
            name = "Salary",
            isIncome = true,
            emphasize = true,
            onClick = {})
    }
}

@PreviewLightDark
@Composable
private fun PreviewTopExpenseCategory() {
    AppTheme {
        CategoryItem(
            modifier = Modifier,
            name = "     Mobile phone",
            isIncome = false,
            emphasize = true,
            onClick = {})
    }
}

@PreviewLightDark
@Composable
private fun PreviewPositiveAccount() {
    AppTheme {
        AccountItem(
            modifier = Modifier,
            name = "Bank account",
            balance = "$123.45",
            positiveBalance = true,
            onClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewPositiveNegative() {
    AppTheme {
        AccountItem(
            modifier = Modifier,
            name = "Bank account",
            balance = "$123.45",
            positiveBalance = false,
            onClick = {}
        )
    }
}
