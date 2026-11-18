package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onEach
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_group_no_items
import moneywallet.composeapp.generated.resources.baseline_add_24
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.accounts.presentation.list.AccountItemComponent
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountGroupUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.Uuid

@OptIn(FlowPreview::class)
@Composable
fun AccountGroupsContentScreen(
    groups: ImmutableList<AccountGroupUiModel>,
    onEditClick: (Uuid) -> Unit,
    onDeleteClick: (AccountGroupUiModel) -> Unit,
    onAccountClick: (AccountUiModel) -> Unit,
    onAccountLongClick: (AccountUiModel) -> Unit
) {
    val lazyListState = rememberLazyListState()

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
                FloatingActionButton(onClick = { onEditClick(emptyGuid()) }) {
                    Icon(painterResource(Res.drawable.baseline_add_24), null)
                }
            }
        }
    ) { innerPaddings ->
        val haptics = LocalHapticFeedback.current

        LazyColumn(
            modifier = Modifier
                .fillMaxSize(),
//                .padding(innerPaddings),
            state = lazyListState
        ) {
            if (groups.isEmpty())
                item {
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 55.dp)
                            .animateItem(),
                        text = stringResource(Res.string.account_group_no_items),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 30.sp),
                        textAlign = TextAlign.Center
                    )
                }

            groups.forEach { group ->
                stickyHeader(key = group.id) {
                    val editHandler = remember(group.id) { { onEditClick(group.id) } }
                    val deleteHandler = remember(group.id) { { onDeleteClick(group) } }
                    GroupHeader(
                        modifier = Modifier.animateItem(),
                        name = group.name,
                        balance = group.balance.text,
                        onEditClick = editHandler,
                        onDeleteClick = deleteHandler
                    )
                }
                items(
                    items = group.accounts,
                    key = { "${group.id}_${it.id}" },
                    contentType = { it.type }
                ) {
                    val clickHandler = remember(it.id) { { onAccountClick(it) } }
                    val longClickHandler = remember(it.id) {
                        {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAccountLongClick(it)
                        }
                    }
                    AccountItemComponent(
                        modifier = Modifier
                            .animateItem()
                            .padding(12.dp),
                        item = it,
                        onClick = clickHandler,
                        onLongClick = longClickHandler,
                        nameModifier = Modifier.sharedAccountTitle(it.id)
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewAccountGroupsContentScreen() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountGroupsContentScreen(
            groups = persistentListOf(
                AccountGroupUiModel(
                    Uuid.new(), "Foo", AccountBalance.ZERO, persistentListOf(
                        AccountUiModel.GenericAccountUiModel(
                            Uuid.new(),
                            "Foo",
                            AccountType.DebitCard,
                            balance = AccountBalance.ZERO
                        ),
                        AccountUiModel.EMPTY,
                        AccountUiModel.GenericAccountUiModel(
                            Uuid.new(),
                            "Bar",
                            AccountType.CreditCard,
                            balance = AccountBalance.ZERO
                        )
                    )
                ),
                AccountGroupUiModel(
                    Uuid.new(), "Bar", AccountBalance.ZERO, persistentListOf(
                        AccountUiModel.GenericAccountUiModel(
                            Uuid.new(),
                            "Foo",
                            AccountType.DebitCard,
                            balance = AccountBalance.ZERO
                        ),
                        AccountUiModel.EMPTY,
                        AccountUiModel.GenericAccountUiModel(
                            Uuid.new(),
                            "Bar",
                            AccountType.CreditCard,
                            balance = AccountBalance.ZERO
                        )
                    )
                )
            ),
            onEditClick = {},
            onDeleteClick = {},
            onAccountClick = {},
            onAccountLongClick = {}
        )
    }
}
