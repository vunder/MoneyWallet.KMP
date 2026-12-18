package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_24
import moneywallet.composeapp.generated.resources.category_transfer
import moneywallet.uikit.generated.resources.Res as UikitRes
import moneywallet.uikit.generated.resources.baseline_search_24
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@Composable
fun CategoryAndAccountSelectDialogContent(
    topCategories: ImmutableList<CategoryUiModel> = persistentListOf(),
    categories: ImmutableList<CategoryUiModel>,
    onFilterChange: (String) -> Unit,
    onCategorySelect: (CategoryUiModel) -> Unit,
    accounts: ImmutableList<AccountUiModel> = persistentListOf(),
    onAccountSelect: (AccountUiModel) -> Unit = {},
    isSearchActive: Boolean = false,
    selectedCategory: Uuid? = null,
    selectedAccount: Uuid? = null,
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
        LaunchedEffect(isSearchActive) {
            if (isSearchActive) {
                focusRequester.requestFocus()
            } else {
                focusRequester.freeFocus()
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
            placeholder = { Icon(painterResource(UikitRes.drawable.baseline_search_24), null) },
            trailingIcon = if (onAddCategory != null)
                { ->
                    IconButton(onAddCategory) {
                        Icon(
                            painterResource(Res.drawable.baseline_add_24),
                            null
                        )
                    }
                }
            else
                null,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent
            )
        )

        Spacer(modifier = Modifier.size(16.dp))

        val lazyListState = rememberLazyListState()
        if (selectedAccount == null && selectedCategory != null && selectedCategory.isNotEmpty()) {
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
            items(items = topCategories, contentType = { "category" }) {
                CategoryItem(
                    modifier = Modifier.fillMaxWidth(),
                    name = it.name,
                    isIncome = it is CategoryUiModel.IncomeCategoryUiModel,
                    emphasize = true,
                    onClick = { onCategorySelect(it) }
                )
            }

            items(items = categories, contentType = { "category" }) {
                CategoryItem(
                    modifier = Modifier.fillMaxWidth(),
                    name = it.name,
                    isIncome = it is CategoryUiModel.IncomeCategoryUiModel,
                    emphasize = false,
                    onClick = { onCategorySelect(it) }
                )
            }

            items(items = filteredAccounts, contentType = { "account" }) {
                AccountItem(
                    modifier = Modifier.fillMaxWidth(),
                    name = it.name,
                    balance = it.balance.text,
                    positiveBalance = (it.balance.value.isZero()
                            || it.balance.value.abs().toDouble() < 1e-6)
                            || it.balance.value > BigDecimal.ZERO,
                    onClick = { onAccountSelect(it) }
                )
            }
        }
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
            text = stringResource(Res.string.category_transfer, name),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            maxLines = 1
        )
        Text(
            text = balance,
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = if (positiveBalance) customColors.accountPositiveBalanceColor else customColors.accountNegativeBalanceColor
            )
        )
    }
}

@Preview
@Composable
private fun PreviewCategoryAndAccountSelectDialogContent() {
    AppTheme {
        CategoryAndAccountSelectDialogContent(
            topCategories = persistentListOf(
                CategoryUiModel.ExpenseCategoryUiModel(Uuid.new(), "Food", "", ""),
                CategoryUiModel.ExpenseCategoryUiModel(Uuid.new(), "    Gas", "", ""),
                CategoryUiModel.IncomeCategoryUiModel(Uuid.new(), "Salary", "", "")
            ),
            categories = persistentListOf(
                CategoryUiModel.ExpenseCategoryUiModel(Uuid.new(), "Food", "", ""),
                CategoryUiModel.ExpenseCategoryUiModel(Uuid.new(), "    Gas", "", ""),
                CategoryUiModel.IncomeCategoryUiModel(Uuid.new(), "Salary", "", "")
            ),
            onFilterChange = {},
            accounts = persistentListOf(
                AccountUiModel.GenericAccountUiModel(
                    Uuid.new(),
                    "Some account",
                    AccountType.BankAccount,
                    null,
                    AccountBalance.ZERO
                ),
                AccountUiModel.GenericAccountUiModel(
                    Uuid.new(),
                    "My cash",
                    AccountType.Cash,
                    null,
                    AccountBalance.ZERO
                )
            ),
            onCategorySelect = {},
            onAccountSelect = {},
            isSearchActive = false,
            selectedCategory = null,
            selectedAccount = null
        )
    }
}

@Preview
@Composable
private fun PreviewPositiveAccount() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountItem(
            modifier = Modifier,
            name = "Bank account",
            balance = "$123.45",
            positiveBalance = true,
            onClick = {}
        )
    }
}

@Preview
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
