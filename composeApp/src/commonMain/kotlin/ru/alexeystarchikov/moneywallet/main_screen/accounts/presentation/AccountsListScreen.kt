package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.accounts.presentation.list.AccountItemComponent
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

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
                Icon(Icons.Default.Add, null)
            }
        }
    ) { innerPaddings ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPaddings),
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
                        .padding(16.dp)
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
            accounts = persistentListOf(),
            onAdd = {},
            onClick = { },
            onLongClick = { }
        )
    }
}
