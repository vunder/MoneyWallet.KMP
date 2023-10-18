package ru.alexeystarchikov.moneywallet.Reports.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.UUID

@Composable
fun getReportCurrencySettingsValue(currencyId: UUID, database: MoneyWalletDatabase): String {
    val currency by database.currencyRepo.byId(currencyId).collectAsStateWithLifecycle(
        initialValue = Currency.UNKNOWN
    )
    return if (currency == null) {
        val mainCurrency by database.currencyRepo.mainCurrency.collectAsStateWithLifecycle(
            initialValue = Currency.UNKNOWN
        )
        "${mainCurrency.name}, ${mainCurrency.suffix}"
    } else {
        "${currency?.name}, ${currency?.suffix}"
    }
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
