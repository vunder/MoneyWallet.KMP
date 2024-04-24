package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onEach
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.groups.AccountGroupEditActivity
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountGroupUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.util.UUID

@OptIn(FlowPreview::class, ExperimentalFoundationApi::class)
@Composable
fun AccountGroupsContentScreen(
    groups: ImmutableList<AccountGroupUiModel>,
    onEditClick: (UUID) -> Unit,
    onDeleteClick: (AccountGroupUiModel) -> Unit,
    onAccountClick: (AccountUiModel) -> Unit,
    onAccountLongClick: (AccountUiModel) -> Unit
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
                    val accountGroupEditIntent = AccountGroupEditActivity.newIntent(localContext)
                    localContext.startActivity(accountGroupEditIntent)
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
            if (groups.isEmpty())
                item {
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 55.dp)
                            .animateItemPlacement(),
                        text = stringResource(id = R.string.account_group_no_items),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 30.sp),
                        textAlign = TextAlign.Center
                    )
                }

            groups.forEach { group ->
                stickyHeader {
                    GroupHeader(
                        name = group.name,
                        balance = group.balance.text,
                        onEditClick = { onEditClick(group.id) },
                        onDeleteClick = { onDeleteClick(group) }
                    )
                }
                items(items = group.accounts, key = { "${group.id}_${it.id}" }) {
                    when (it) {
                        is AccountUiModel.CreditCardAccountUiModel ->
                            CreditCardListItem(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .animateItemPlacement(),
                                item = it,
                                onClick = { onAccountClick(it) },
                                onLongClick = { onAccountLongClick(it) }
                            )

                        is AccountUiModel.DebitCardAccountUiModel ->
                            DebitCardListItem(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .animateItemPlacement(),
                                item = it,
                                onClick = { onAccountClick(it) },
                                onLongClick = { onAccountLongClick(it) }
                            )

                        is AccountUiModel.LoanAccountUiModel ->
                            LoanListItem(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .animateItemPlacement(),
                                item = it,
                                onClick = { onAccountClick(it) },
                                onLongClick = { onAccountLongClick(it) }
                            )

                        else ->
                            AccountListItem(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .animateItemPlacement(),
                                item = it,
                                onClick = { onAccountClick(it) },
                                onLongClick = { onAccountLongClick(it) }
                            )
                    }
                }
            }
        }
    }
}


@PreviewLightDark
@Composable
private fun PreviewAccountGroupsContentScreen() {
    AppTheme {
        AccountGroupsContentScreen(
            groups = persistentListOf(),
            onEditClick = {},
            onDeleteClick = {},
            onAccountClick = {},
            onAccountLongClick = {}
        )
    }
}
