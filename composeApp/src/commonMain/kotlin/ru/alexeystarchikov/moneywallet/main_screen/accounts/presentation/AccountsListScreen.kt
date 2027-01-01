package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.accounts_closed_count
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountRowUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

private val MaxColumnWidth = 640.dp
private val WideRowEndPadding = 48.dp

@Composable
fun AccountsListScreen(
    accounts: ImmutableList<AccountRowUiModel>,
    closedAccounts: ImmutableList<AccountRowUiModel>,
    isClosedExpanded: Boolean,
    onClosedToggle: () -> Unit,
    onClick: (AccountUiModel) -> Unit,
    onLongClick: (AccountUiModel) -> Unit,
    openAccountId: Uuid? = null,
    actions: AccountActions? = null,
    header: @Composable () -> Unit = {}
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // One column even in wide lists, so that the custom order of accounts stays clear.
        // Padding instead of a narrower list: it can be scrolled from the sides too.
        val sidePadding = max(ScreenPadding, (maxWidth - MaxColumnWidth) / 2)
        val config = AccountRowsConfig(
            openAccountId = openAccountId,
            onClick = onClick,
            onLongClick = onLongClick,
            actions = actions,
            cardWidth = maxWidth - sidePadding * 2,
            // Wide rows have enough space for the whole ⋮ button
            endPadding = if (maxWidth >= MaxColumnWidth) WideRowEndPadding else AccountRowPadding
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = sidePadding,
                top = ScreenPadding,
                end = sidePadding,
                bottom = FabClearance
            )
        ) {
            item(key = "header") { header() }
            item(key = "spacer") { Spacer(Modifier.height(CardSpacing)) }
            accountRows(
                rows = accounts,
                key = { it.account.id },
                hasHeader = false,
                config = config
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
                        config = config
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
