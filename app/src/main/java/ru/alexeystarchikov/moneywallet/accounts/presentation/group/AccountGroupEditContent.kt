package ru.alexeystarchikov.moneywallet.accounts.presentation.group

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.presentation.list.AccountItemComponent
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AccountGroupEditContent(
    modifier: Modifier = Modifier,
    name: String,
    onNameChange: (String) -> Unit,
    accounts: ImmutableList<AccountUiModel>,
    onAddAccount: () -> Unit,
    onDeleteAccount: (AccountUiModel) -> Unit,
    onOrderChanged: (Int, Int) -> Unit
) {
    Column(modifier = modifier) {
        TextField(
            modifier = Modifier.fillMaxWidth(),
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(id = R.string.account_group_edit_name)) },
            maxLines = 1
        )

        Spacer(Modifier.size(16.dp))

        TextButton(onClick = onAddAccount) {
            Icon(Icons.Default.Add, null)
            Text(stringResource(id = R.string.account_group_edit_add_account))
        }

        Box(Modifier.fillMaxSize()) {
//            AnimatedVisibility(
//                modifier = Modifier.fillMaxWidth(),
//                visible = accounts.isEmpty(),
//                enter = fadeIn(),
//                exit = fadeOut()
//            ) {
//                Text(
//                    modifier = Modifier
//                        .fillMaxWidth(),
//                    text = stringResource(id = R.string.account_no_accounts),
//                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 30.sp),
//                    textAlign = TextAlign.Center
//                )
//            }

            val list = remember(accounts) { mutableStateListOf(*accounts.toTypedArray()) }
            val reorderState = rememberReorderableLazyListState({ from, to ->
                list.add(to.index, list.removeAt(from.index))
                onOrderChanged(from.index, to.index)
            })

            //account_group_edit_delete_account

            LazyColumn(
                state = reorderState.listState,
                modifier = Modifier.reorderable(reorderState)
            ) {
                items(items = list, key = { it.id }) {
                    ReorderableItem(reorderState, key = it.id) { isDragging ->
                        val elevation =
                            animateDpAsState(
                                if (isDragging) 16.dp else 0.dp,
                                label = "reorder"
                            )
                        Row(
                            modifier = Modifier.fillMaxWidth().shadow(elevation.value).animateItemPlacement().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AccountItemComponent(
                                modifier = Modifier.weight(1f),
                                item = it
                            )
                            Icon(
                                modifier = Modifier
                                    .detectReorder(reorderState),
                                imageVector = Icons.Default.Menu,
                                contentDescription = null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewAccountGroupEditContent() {
    AppTheme {
        AccountGroupEditContent(
            name = "",
            onNameChange = {},
            accounts = persistentListOf(),
            onAddAccount = {},
            onDeleteAccount = {},
            onOrderChanged = { _, _ -> }
        )
    }
}
