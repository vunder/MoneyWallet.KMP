package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.accounts_closed_count
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountRowUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableList

@Composable
fun AccountsListScreen(
    accounts: ImmutableList<AccountRowUiModel>,
    closedAccounts: ImmutableList<AccountRowUiModel>,
    isClosedExpanded: Boolean,
    onClosedToggle: () -> Unit,
    onClick: (AccountUiModel) -> Unit,
    onLongClick: (AccountUiModel) -> Unit,
    header: @Composable () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = FabClearance)
    ) {
        item(key = "header") { header() }
        item(key = "spacer") { Spacer(Modifier.height(CardSpacing)) }
        accountRows(
            rows = accounts,
            key = { it.account.id },
            hasHeader = false,
            onClick = onClick,
            onLongClick = onLongClick
        )
        if (closedAccounts.isNotEmpty()) {
            item(key = "closed-header") {
                CollapsibleCardHeader(
                    modifier = Modifier.animateItem(),
                    title = stringResource(Res.string.accounts_closed_count, closedAccounts.size),
                    isExpanded = isClosedExpanded,
                    hasRows = true,
                    onToggle = onClosedToggle
                )
            }
            if (isClosedExpanded)
                accountRows(
                    rows = closedAccounts,
                    key = { it.account.id },
                    hasHeader = true,
                    onClick = onClick,
                    onLongClick = onLongClick
                )
        }
    }
}

@Preview
@Composable
private fun PreviewAccountsListScreen() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountsListScreen(
            accounts = previewAccountRows.toImmutableList(),
            closedAccounts = persistentListOf(AccountRowUiModel(AccountUiModel.EMPTY)),
            isClosedExpanded = true,
            onClosedToggle = {},
            onClick = {},
            onLongClick = {},
            header = { AccountsHeader(previewAccountsSummary, isGroups = false, onGroupsChange = {}) }
        )
    }
}
