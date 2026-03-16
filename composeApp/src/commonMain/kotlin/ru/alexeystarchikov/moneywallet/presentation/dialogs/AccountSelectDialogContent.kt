package ru.alexeystarchikov.moneywallet.presentation.dialogs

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_search_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.uuid.Uuid

@Composable
fun AccountSelectDialogContent(
    accounts: ImmutableList<AccountUiModel>,
    onAccountSelected: (AccountUiModel) -> Unit,
    selectedAccount: Uuid? = null
) {
    Surface(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            var searchQuery by remember { mutableStateOf("") }
            TextField(
                modifier = Modifier.fillMaxWidth(),
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(painterResource(Res.drawable.baseline_search_24), null) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )

            Spacer(modifier = Modifier.size(16.dp))

            val lazyListState = rememberLazyListState()
            if (selectedAccount != null && selectedAccount.isNotEmpty() && searchQuery.isBlank()) {
                var scrolled by remember { mutableStateOf(false) }
                if (!scrolled)
                    LaunchedEffect(accounts) {
                        if (accounts.isNotEmpty()) {
                            val index = accounts.indexOfFirst { i -> i.id == selectedAccount }
                            if (index >= 0) {
                                lazyListState.scrollToItem(index)
                                scrolled = true
                            }
                        }
                    }
            }

            val filteredAccounts = remember(searchQuery, accounts) {
                accounts.filter {
                    searchQuery.isBlank() or it.name.contains(
                        searchQuery.trim(),
                        true
                    )
                }
            }
            LazyColumn(state = lazyListState, modifier = Modifier.fillMaxWidth()) {
                items(
                    items = filteredAccounts,
                    key = { it.id }
                ) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAccountSelected(item) }
                            .padding(vertical = 16.dp)
                    ) {
                        Text(
                            modifier = Modifier.weight(1f),
                            text = item.name,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = item.balance.text,
//                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.End,
                            color = when {
                                item.balance.value >= BigDecimal.ZERO -> customColors.accountPositiveBalanceColor
                                item.balance.value.abs()
                                    .toDouble() < 1e-6 -> customColors.accountPositiveBalanceColor

                                else -> customColors.accountNegativeBalanceColor
                            }
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewAccountSelectDialogContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountSelectDialogContent(
            accounts = persistentListOf(
                AccountUiModel.GenericAccountUiModel(
                    id = Uuid.new(),
                    name = "Bank account",
                    type = AccountType.BankAccount,
                    balance = AccountBalance(BigDecimal.fromDouble(144.2), "$144.2")
                ),
                AccountUiModel.GenericAccountUiModel(
                    id = Uuid.new(),
                    name = "Cash",
                    type = AccountType.Cash,
                    balance = AccountBalance(BigDecimal.ZERO, "0p.")
                ),
                AccountUiModel.GenericAccountUiModel(
                    id = Uuid.new(),
                    name = "Credit Card",
                    type = AccountType.CreditCard,
                    balance = AccountBalance(BigDecimal.fromDouble(-29654.34), "-$29654.34")
                ),
            ),
            onAccountSelected = {}
        )
    }
}
