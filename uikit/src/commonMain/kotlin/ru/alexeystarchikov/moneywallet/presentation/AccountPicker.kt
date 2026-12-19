package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.uikit.generated.resources.Res
import moneywallet.uikit.generated.resources.account_picker_clear_search
import moneywallet.uikit.generated.resources.account_picker_search
import moneywallet.uikit.generated.resources.baseline_clear_24
import moneywallet.uikit.generated.resources.baseline_search_24
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.uuid.Uuid

/** Account shown by [AccountPickerRow]; [balance] is already formatted. Closed ones are dimmed. */
data class AccountPickerItem(
    val id: Uuid,
    val name: String,
    val balance: String,
    val isNegativeBalance: Boolean,
    val isClosed: Boolean = false
)

/**
 * Account search shared by every list of [AccountPickerRow]s. Ignores case and spaces around
 * [query]; a blank one keeps all accounts.
 */
fun List<AccountPickerItem>.filterByName(query: String): List<AccountPickerItem> =
    filter { it.name.contains(query.trim(), ignoreCase = true) }

/** Account row. [label] replaces the account name where the list needs to say more than that. */
@Composable
fun AccountPickerRow(
    account: AccountPickerItem,
    onClick: () -> Unit,
    label: String = account.name
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp)
    ) {
        AccountNameAndBalance(account, label)
    }
}

@Composable
internal fun RowScope.AccountNameAndBalance(
    account: AccountPickerItem,
    label: String = account.name
) {
    val alpha = if (account.isClosed) .5f else 1f
    Text(
        modifier = Modifier.weight(1f),
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        // Set explicitly: the row may be used outside a Surface
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)
    )
    Text(
        text = account.balance,
        textAlign = TextAlign.End,
        color = (if (account.isNegativeBalance)
            customColors.accountNegativeBalanceColor
        else
            customColors.accountPositiveBalanceColor).copy(alpha = alpha)
    )
}

@Composable
internal fun AccountSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // The default placeholder color is hard to tell from typed text in our theme
    val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .75f)
    TextField(
        modifier = modifier.fillMaxWidth(),
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(Res.string.account_picker_search)) },
        leadingIcon = { Icon(painterResource(Res.drawable.baseline_search_24), null) },
        trailingIcon = if (query.isEmpty()) null else {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        painterResource(Res.drawable.baseline_clear_24),
                        stringResource(Res.string.account_picker_clear_search)
                    )
                }
            }
        },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedPlaceholderColor = placeholderColor,
            unfocusedPlaceholderColor = placeholderColor
        )
    )
}

/** Searchable list for choosing one account. Opens scrolled to [selectedId]. */
@Composable
fun AccountPicker(
    accounts: ImmutableList<AccountPickerItem>,
    onSelect: (Uuid) -> Unit,
    selectedId: Uuid? = null
) {
    Surface(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            var searchQuery by remember { mutableStateOf("") }
            AccountSearchField(query = searchQuery, onQueryChange = { searchQuery = it })

            Spacer(modifier = Modifier.size(16.dp))

            val lazyListState = rememberLazyListState()
            var scrolled by remember { mutableStateOf(false) }
            LaunchedEffect(accounts, searchQuery.isBlank()) {
                if (scrolled || searchQuery.isNotBlank()) return@LaunchedEffect
                val index = accounts.indexOfFirst { it.id == selectedId }
                if (index >= 0) {
                    lazyListState.scrollToItem(index)
                    scrolled = true
                }
            }

            val filteredAccounts = remember(searchQuery, accounts) {
                accounts.filterByName(searchQuery)
            }
            LazyColumn(state = lazyListState, modifier = Modifier.fillMaxWidth()) {
                items(items = filteredAccounts, key = { it.id }) { item ->
                    AccountPickerRow(account = item, onClick = { onSelect(item.id) })
                }
            }
        }
    }
}

/** [AccountPicker] in its own dialog, for callers without a dialog navigation route. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountPickerDialog(
    accounts: ImmutableList<AccountPickerItem>,
    onSelect: (Uuid) -> Unit,
    onDismiss: () -> Unit,
    selectedId: Uuid? = null
) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        AccountPicker(accounts = accounts, onSelect = onSelect, selectedId = selectedId)
    }
}

@Preview
@Composable
private fun PreviewAccountPicker() {
    AppTheme {
        AccountPicker(
            accounts = persistentListOf(
                AccountPickerItem(Uuid.random(), "Bank account", "$144.2", false),
                AccountPickerItem(Uuid.random(), "Cash", "0p.", false, isClosed = true),
                AccountPickerItem(Uuid.random(), "Credit Card", "-$29654.34", true)
            ),
            onSelect = {}
        )
    }
}
