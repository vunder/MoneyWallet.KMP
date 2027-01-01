package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_group_no_items
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountGroupUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@Composable
fun AccountGroupsContentScreen(
    groups: ImmutableList<AccountGroupUiModel>,
    isExpanded: (Uuid) -> Boolean,
    onToggle: (Uuid) -> Unit,
    onEditClick: (Uuid) -> Unit,
    onDeleteClick: (AccountGroupUiModel) -> Unit,
    onAccountClick: (AccountUiModel) -> Unit,
    onAccountLongClick: (AccountUiModel) -> Unit,
    header: @Composable () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = FabClearance)
    ) {
        item(key = "header") { header() }
        if (groups.isEmpty())
            item(key = "empty") {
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
            val expanded = isExpanded(group.id)
            item(key = group.id, contentType = "group") {
                GroupHeader(
                    modifier = Modifier.animateItem(),
                    name = group.name,
                    balance = group.balance.text,
                    isExpanded = expanded,
                    hasAccounts = group.accounts.isNotEmpty(),
                    onToggle = { onToggle(group.id) },
                    onEditClick = { onEditClick(group.id) },
                    onDeleteClick = { onDeleteClick(group) }
                )
            }
            if (expanded)
                accountRows(
                    rows = group.accounts,
                    key = { "${group.id}_${it.account.id}" },
                    hasHeader = true,
                    onClick = onAccountClick,
                    onLongClick = onAccountLongClick
                )
        }
    }
}

@Preview
@Composable
private fun PreviewAccountGroupsContentScreen() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountGroupsContentScreen(
            groups = listOf("Everyday", "Savings").map {
                AccountGroupUiModel(Uuid.new(), it, AccountBalance.ZERO, previewAccountRows.toImmutableList())
            }.toImmutableList(),
            isExpanded = { true },
            onToggle = {},
            onEditClick = {},
            onDeleteClick = {},
            onAccountClick = {},
            onAccountLongClick = {},
            header = { AccountsHeader(previewAccountsSummary, isGroups = true, onGroupsChange = {}) }
        )
    }
}
