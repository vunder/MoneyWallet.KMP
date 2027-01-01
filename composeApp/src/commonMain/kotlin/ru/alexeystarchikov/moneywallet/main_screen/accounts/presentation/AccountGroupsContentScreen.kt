package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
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
import ru.alexeystarchikov.moneywallet.presentation.TwoColumns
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
    openAccountId: Uuid? = null,
    actions: AccountActions? = null,
    header: @Composable () -> Unit = {}
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val contentWidth = maxWidth - ScreenPadding * 2
        val hasTwoColumns = with(LocalDensity.current) {
            with(TwoColumns) { hasTwoColumns(contentWidth.roundToPx(), CardSpacing.roundToPx()) }
        }
        val config = AccountRowsConfig(
            openAccountId = openAccountId,
            onClick = onAccountClick,
            onLongClick = onAccountLongClick,
            actions = actions,
            cardWidth = if (hasTwoColumns) (contentWidth - CardSpacing) / 2 else contentWidth
        )
        val groupHeader = @Composable { group: AccountGroupUiModel, modifier: Modifier ->
            GroupHeader(
                modifier = modifier,
                name = group.name,
                balance = group.balance.text,
                isExpanded = isExpanded(group.id),
                hasAccounts = group.accounts.isNotEmpty(),
                onToggle = { onToggle(group.id) },
                onEditClick = { onEditClick(group.id) },
                onDeleteClick = { onDeleteClick(group) },
                isCompact = isAmountUnderName(group.balance.text, config.cardWidth)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = ScreenPadding,
                top = ScreenPadding,
                end = ScreenPadding,
                bottom = FabClearance
            )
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
            else if (hasTwoColumns)
                item(key = "columns") { GroupColumns(groups, isExpanded, config, groupHeader) }
            else
                groups.forEach { group ->
                    item(key = group.id, contentType = "group") { groupHeader(group, Modifier.animateItem()) }
                    if (isExpanded(group.id))
                        accountRows(
                            rows = group.accounts,
                            key = { "${group.id}_${it.account.id}" },
                            hasHeader = true,
                            config = config
                        )
                }
        }
    }
}

/**
 * Groups alternate between two columns by their order only, so collapsing never moves a card to the other column,
 * and each column stacks on its own. Lazy grids can't do both, so all the groups are one list item.
 */
@Composable
private fun GroupColumns(
    groups: ImmutableList<AccountGroupUiModel>,
    isExpanded: (Uuid) -> Boolean,
    config: AccountRowsConfig,
    groupHeader: @Composable (AccountGroupUiModel, Modifier) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(CardSpacing)) {
        repeat(2) { column ->
            Column(Modifier.weight(1f)) {
                groups.filterIndexed { index, _ -> index % 2 == column }.forEach { group ->
                    key(group.id) {
                        Column(Modifier.animateContentSize()) {
                            groupHeader(group, Modifier)
                            if (isExpanded(group.id))
                                group.accounts.forEachIndexed { index, row ->
                                    key(row.account.id) {
                                        AccountCardRow(
                                            row = row,
                                            index = index,
                                            count = group.accounts.size,
                                            hasHeader = true,
                                            config = config
                                        )
                                    }
                                }
                        }
                    }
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
