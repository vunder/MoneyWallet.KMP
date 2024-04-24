package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onEach
import ru.alexeystarchikov.moneywallet.accounts.AccountEditActivity
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.util.UUID

@OptIn(FlowPreview::class, ExperimentalFoundationApi::class)
@Composable
fun AccountsListScreen(
    accounts: ImmutableList<AccountUiModel>,
    onClick: (UUID, AccountType) -> Unit,
    onLongClick: (AccountUiModel) -> Unit
) {
    val lazyListState = rememberLazyListState()
    val localContext = LocalContext.current

    Scaffold(
        floatingActionButton = {
            var fabVisibility by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                snapshotFlow { lazyListState.firstVisibleItemScrollOffset }
                    .onEach { fabVisibility = false }
                    .debounce(500)
                    .onEach { fabVisibility = true }
                    .collect {}
            }

            AnimatedVisibility(visible = fabVisibility) {
                FloatingActionButton(onClick = {
                    val transactionIntent = AccountEditActivity.newIntent(localContext)
                    localContext.startActivity(transactionIntent)
                }) {
                    Icon(Icons.Default.Add, null)
                }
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
                when (it) {
                    is AccountUiModel.CreditCardAccountUiModel ->
                        CreditCardListItem(
                            modifier = Modifier
                                .padding(16.dp)
                                .animateItemPlacement(),
                            item = it,
                            onClick = { onClick(it.id, it.type) },
                            onLongClick = { onLongClick(it) }
                        )

                    is AccountUiModel.DebitCardAccountUiModel ->
                        DebitCardListItem(
                            modifier = Modifier
                                .padding(16.dp)
                                .animateItemPlacement(),
                            item = it,
                            onClick = { onClick(it.id, it.type) },
                            onLongClick = { onLongClick(it) }
                        )

                    is AccountUiModel.LoanAccountUiModel ->
                        LoanListItem(
                            modifier = Modifier
                                .padding(16.dp)
                                .animateItemPlacement(),
                            item = it,
                            onClick = { onClick(it.id, it.type) },
                            onLongClick = { onLongClick(it) }
                        )

                    else ->
                        AccountListItem(
                            modifier = Modifier
                                .padding(16.dp)
                                .animateItemPlacement(),
                            item = it,
                            onClick = { onClick(it.id, it.type) },
                            onLongClick = { onLongClick(it) }
                        )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewAccountsListScreen() {
    AppTheme {
        AccountsListScreen(
            accounts = persistentListOf(),
            onClick = { _, _ -> },
            onLongClick = { }
        )
    }
}
