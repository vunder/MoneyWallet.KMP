package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_account_settings_message
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.preferences.csv_import.application.CsvImportViewModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSettingsStageScreen(
    viewModel: CsvImportViewModel,
    modifier: Modifier
) {
    val accountToImport by viewModel.accountsMapping.collectAsState()
    val currencies by viewModel.currencies.collectAsState(initial = persistentListOf())
    val accounts by viewModel.accounts.collectAsState(initial = persistentListOf())

    var amountDialog by remember { mutableStateOf(false) }
    var accountName by remember { mutableStateOf("") }
    var amountValue by remember { mutableStateOf(BigDecimal.ZERO) }
    if (amountDialog) {
        val amountViewModel = koinViewModel<AmountViewModel>()
        amountViewModel.setup(
            amountValue,
            currencies.firstOrNull { it.isMain }?.digits ?: 2,
            amountValue <= BigDecimal.ZERO
        )
        BasicAlertDialog(onDismissRequest = { amountDialog = false }) {
            AmountSelectDialogContent(
                viewModel = amountViewModel,
                onDismiss = { amountDialog = false },
                onAmountSelected = {
                    viewModel.setStartBalance(accountName, amountViewModel.getCurrentNumber())
                    amountDialog = false
                }
            )
        }
    }

    LazyColumn(modifier = modifier) {
        stickyHeader {
            Text(
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface),
                text = stringResource(Res.string.prefs_database_import_from_csv_account_settings_message),
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(items = accountToImport) { item ->
            ImportAccountListItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp)
                    .animateItem(),
                sourceName = item.sourceName,
                currencies = currencies,
                accounts = accounts,
                allowSelectAccount = item.allowSelectExistingAccount,
                useExistingAccount = item.useExistingAccount,
                onUseExistingAccountChange = { viewModel.setUseExisting(item.sourceName, it) },
                accountType = item.type,
                onAccountTypeChange = { viewModel.setAccountType(item.sourceName, it) },
                accountName = item.name,
                onAccountNameChange = { viewModel.setAccountName(item.sourceName, it) },
                currency = item.currency,
                onCurrencyChange = { viewModel.setAccountCurrency(item.sourceName, it) },
                description = item.description,
                onDescriptionChange = { viewModel.setAccountDescription(item.sourceName, it) },
                balanceText = remember {
                    mutableStateOf(
                        item.startBalance.formatWith(
                            currentPlatform,
                            item.currency,
                            true
                        )
                    )
                },
                onBalanceClick = {
                    accountName = item.sourceName
                    amountValue = item.startBalance
                    amountDialog = true
                },
                account = item.existingAccount,
                onAccountChange = { viewModel.setAccount(item.sourceName, it) },
            )
        }
    }
}
