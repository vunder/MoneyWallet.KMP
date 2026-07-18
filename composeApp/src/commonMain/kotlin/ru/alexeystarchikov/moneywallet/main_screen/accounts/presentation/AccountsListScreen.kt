package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.accounts.presentation.list.AccountItemComponent
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.Uuid

@Composable
fun AccountsListScreen(
    accounts: ImmutableList<AccountUiModel>,
    onAdd: () -> Unit,
    onClick: (AccountUiModel) -> Unit,
    onLongClick: (AccountUiModel) -> Unit
) {
    val lazyListState = rememberLazyListState()

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(painterResource(Res.drawable.baseline_add_24), null)
            }
        }
    ) { innerPaddings ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize(),
//                .padding(innerPaddings),
            state = lazyListState,
        ) {
            items(
                items = accounts,
                key = { it.id },
                contentType = { it.type }
            ) {
                val clickHandler = remember(it.id) { { onClick(it) } }
                val longClickHandler = remember(it.id) { { onLongClick(it) } }
                AccountItemComponent(
                    modifier = Modifier
                        .padding(12.dp)
                        .animateItem(),
                    item = it,
                    onClick = clickHandler,
                    onLongClick = longClickHandler
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewAccountsListScreen() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountsListScreen(
            accounts = persistentListOf(
                AccountUiModel.EMPTY,
                AccountUiModel.GenericAccountUiModel(
                    Uuid.new(),
                    "Foo",
                    AccountType.DebitCard,
                    balance = AccountBalance.ZERO
                ),
                AccountUiModel.GenericAccountUiModel(
                    Uuid.new(),
                    "Bar",
                    AccountType.CreditCard,
                    balance = AccountBalance.ZERO
                ),
                AccountUiModel.GenericAccountUiModel(
                    Uuid.new(),
                    "Goo",
                    AccountType.Cash,
                    balance = AccountBalance.ZERO
                ),
                AccountUiModel.GenericAccountUiModel(
                    Uuid.new(),
                    "Goo",
                    AccountType.Cash,
                    balance = AccountBalance.ZERO
                ),
                AccountUiModel.GenericAccountUiModel(
                    Uuid.new(),
                    "Goo",
                    AccountType.Cash,
                    balance = AccountBalance.ZERO
                ),
                AccountUiModel.GenericAccountUiModel(
                    Uuid.new(),
                    "Goo",
                    AccountType.Other,
                    balance = AccountBalance.ZERO
                ),
                AccountUiModel.GenericAccountUiModel(
                    Uuid.new(),
                    "Goo",
                    AccountType.Loan,
                    balance = AccountBalance.ZERO
                ),
                AccountUiModel.GenericAccountUiModel(
                    Uuid.new(),
                    "Goo",
                    AccountType.Credit,
                    balance = AccountBalance.ZERO
                ),
                AccountUiModel.GenericAccountUiModel(
                    Uuid.new(),
                    "Goo",
                    AccountType.Other,
                    balance = AccountBalance.ZERO
                ),
            ),
            onAdd = {},
            onClick = { },
            onLongClick = { }
        )
    }
}
