package ru.alexeystarchikov.moneywallet.reports.presentation.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.currencies.generated.resources.currency_maincurrency
import moneywallet.composeapp.generated.resources.report_settings_report_currency
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import kotlin.uuid.Uuid

@Composable
fun getReportCurrencySettingsValue(viewModel: ReportSettingsViewModel): String {
    val currency by viewModel.currency.collectAsState(initial = Currency.UNKNOWN)

    return if (currency == null || currency!!.isMain)
        stringResource(moneywallet.currencies.generated.resources.Res.string.currency_maincurrency)
    else
        "${currency?.name}, ${currency?.suffix}"

//                lifecycleScope.launch {
//                    if (currencyId.isEmpty() || currencyId == database.currencyRepo.mainCurrency.first().id) {
//                        stringResource(R.string.currency_maincurrency)
//                    } else {
//                        val currency = database.currencyDao[currencyId]
//                            ?: database.currencyRepo.mainCurrency.firstOrNull()
//                            ?: database.currencyRepo.observeAll.first().firstOrNull()
//                            ?: Currency.UNKNOWN
//                        String.format("%s, %s", currency.name, currency.suffix)
//                    }
//                }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencySelectDialog(
    currencies: List<Currency>,
    selectedCurrencyId: Uuid,
    onSelect: (Currency?) -> Unit
) {
    BasicAlertDialog(onDismissRequest = { onSelect(null) }) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(Res.string.report_settings_report_currency)
                )
                currencies.forEach { currency ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = currency.id == selectedCurrencyId,
                                enabled = currency.id != selectedCurrencyId,
                                onClick = { onSelect(currency) },
                                role = Role.RadioButton
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currency.id == selectedCurrencyId,
                            onClick = null
                        )
                        Text(
                            modifier = Modifier.padding(start = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            text = "${currency.name}, ${currency.suffix}"
                        )
                    }
                }
            }
        }
    }
}
