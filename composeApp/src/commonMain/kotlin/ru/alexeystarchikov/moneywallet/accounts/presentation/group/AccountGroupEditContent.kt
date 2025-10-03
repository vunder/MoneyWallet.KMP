package ru.alexeystarchikov.moneywallet.accounts.presentation.group

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_group_edit_add_account
import moneywallet.composeapp.generated.resources.account_group_edit_delete_account
import moneywallet.composeapp.generated.resources.account_group_edit_name
import moneywallet.composeapp.generated.resources.account_no_accounts
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.accounts.presentation.list.AccountItemComponent
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun AccountGroupEditContent(
    modifier: Modifier = Modifier,
    name: String,
    onNameChange: (String) -> Unit,
    accounts: ImmutableList<AccountUiModel>,
    onAddAccount: () -> Unit,
    onDeleteAccount: (AccountUiModel) -> Unit
) {
    Column(modifier = modifier) {
        TextField(
            modifier = Modifier.fillMaxWidth(),
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(Res.string.account_group_edit_name)) },
            singleLine = true
        )

        Spacer(Modifier.size(16.dp))

        TextButton(onClick = onAddAccount) {
            Icon(Icons.Default.Add, null)
            Text(stringResource(Res.string.account_group_edit_add_account))
        }

        Box(Modifier.fillMaxSize()) {
            this@Column.AnimatedVisibility(
                modifier = Modifier.fillMaxWidth(),
                visible = accounts.isEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 30.dp),
                    text = stringResource(Res.string.account_no_accounts),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 30.sp),
                    textAlign = TextAlign.Center
                )
            }

            LazyColumn {
                items(
                    items = accounts,
                    key = { it.id },
                    contentType = { it.type }
                ) { item ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = {
                            if (it == SwipeToDismissBoxValue.EndToStart) {
                                onDeleteAccount(item)
                                true
                            } else {
                                false
                            }
                        }
                    )
                    SwipeToDismissBox(
                        modifier = Modifier.animateItem(),
                        state = dismissState,
                        enableDismissFromStartToEnd = false,
                        backgroundContent = {
                            val color by animateColorAsState(
                                if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart)
                                    MaterialTheme.colorScheme.errorContainer
                                else androidx.compose.ui.graphics.Color.Transparent,
                                label = "Changing color"
                            )
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(color)
                                    .padding(end = 16.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                this@SwipeToDismissBox.AnimatedVisibility(visible = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(Res.string.account_group_edit_delete_account),
                                    )
                                }
                            }
                        },
                        content = {
                            AccountItemComponent(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxWidth(),
                                item = item
                            )
                        }
                    )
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
            onDeleteAccount = {}
        )
    }
}
