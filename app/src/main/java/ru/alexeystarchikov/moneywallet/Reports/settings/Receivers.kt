package ru.alexeystarchikov.moneywallet.Reports.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import kotlin.math.max
import kotlin.math.min

@Composable
fun getReportReceiversSettingsValue(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    val receivers = configuration.receivers
    val includeEmpty = configuration.considerEmptyReceiver()
    return if (receivers == null) {
        stringResource(
            if (includeEmpty)
                R.string.report_settings_receivers_any_receiver
            else
                R.string.report_settings_receivers_all_not_empty_receiver
        )
    } else {
        val receiverNames = ArrayList<String>()
        if (includeEmpty) {
            receiverNames.add(stringResource(R.string.report_settings_receivers_empty_receiver))
        }
        receiverNames.addAll(receivers.mapNotNull { database.receiverDao[it]?.name })
        var idx = min(3, receiverNames.size - if (includeEmpty) 1 else 0)
        idx = max(0, idx)
        var value = receiverNames.subList(0, idx).joinToString(", ")
        if (receivers.size > min(if (includeEmpty) 2 else 3, receivers.size)) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportAtLeastOneReceiverSettingsValue(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    val receivers = configuration.receivers
    return if (receivers == null) {
        stringResource(R.string.report_settings_receivers_all_not_empty_receiver)
    } else {
        var value =
            receivers.map { database.receiverDao[it] }.mapNotNull { it?.name }
                .take(3).joinToString(", ")
        if (receivers.size > 3) {
            value += ", ..."
        }
        value
    }
}
