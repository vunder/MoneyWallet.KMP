package ru.alexeystarchikov.moneywallet.reports.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import moneywallet.reports.generated.resources.Res
import moneywallet.reports.generated.resources.report_settings_receivers_all_not_empty_receiver
import moneywallet.reports.generated.resources.report_settings_receivers_any_receiver
import moneywallet.reports.generated.resources.report_settings_receivers_empty_receiver
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.models.displayName
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel

@Composable
fun getReportReceiversSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val receivers by viewModel.receivers.collectAsState(initial = null)
    val includeEmpty by viewModel.considerEmptyReceiver.collectAsState(initial = false)
    return if (receivers == null) {
        stringResource(
            if (includeEmpty)
                Res.string.report_settings_receivers_any_receiver
            else
                Res.string.report_settings_receivers_all_not_empty_receiver
        )
    } else {
        val receiverNames = ArrayList<String>()
        if (includeEmpty) {
            receiverNames.add(stringResource(Res.string.report_settings_receivers_empty_receiver))
        }
        val allReceivers by viewModel.allReceivers.collectAsState(initial = emptyList())
        receiverNames.addAll(allReceivers.filter { receivers?.contains(it.id) == true }
            .map { it.displayName })
        val idx = receiverNames.size.coerceIn(0, 3)
        var value = receiverNames.subList(0, idx).joinToString(", ")
        if (receiverNames.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportAtLeastOneReceiverSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val receivers by viewModel.receivers.collectAsState(initial = null)
    return if (receivers == null) {
        stringResource(Res.string.report_settings_receivers_all_not_empty_receiver)
    } else {
        val allReceivers by viewModel.allReceivers.collectAsState(initial = emptyList())
        var value =
            allReceivers.filter { receivers?.contains(it.id) == true }.map { it.displayName }
                .take(3).joinToString(", ")
        if (receivers!!.size > 3) {
            value += ", ..."
        }
        value
    }
}