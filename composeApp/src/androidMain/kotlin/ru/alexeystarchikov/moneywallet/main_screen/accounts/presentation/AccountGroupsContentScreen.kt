@file:OptIn(ExperimentalUuidApi::class)

package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onEach
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.presentation.list.AccountItemComponent
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountGroupUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(FlowPreview::class, ExperimentalFoundationApi::class)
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
                    Icon(Icons.Default.Add, null)
                }
            }
        }
    ) { innerPaddings ->
        val haptics = LocalHapticFeedback.current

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
                            .animateItem(),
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
                    AccountItemComponent(
                        modifier = Modifier
                            .padding(16.dp)
                            .animateItem(),
                        item = it,
                        onClick = { onAccountClick(it) },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAccountLongClick(it)
                        }
                    )
                }
            }
        }
    }
}


@PreviewLightDark
@Composable
private fun PreviewAccountGroupsContentScreen() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountGroupsContentScreen(
            groups = persistentListOf(),
            onEditClick = {},
            onDeleteClick = {},
            onAccountClick = {},
            onAccountLongClick = {}
        )
    }
}
