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
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.accounts.presentation.list.AccountItemComponent
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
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
            state = lazyListState
        ) {
            items(items = accounts, key = { it.id }) {
                AccountItemComponent(
                    modifier = Modifier
                        .padding(16.dp)
                        .animateItem(),
                    item = it,
                    onClick = { onClick(it) },
                    onLongClick = { onLongClick(it) }
                )
            }
        }
    }
}

@PreviewLightDark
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
