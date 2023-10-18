package ru.alexeystarchikov.moneywallet.Reports.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency

@Composable
fun getReportFrequencySettingsValue(value: ReportFrequency) =
    stringResource(
        when (value) {
            ReportFrequency.Day -> R.string.report_settings_report_frequency_day
            ReportFrequency.Week -> R.string.report_settings_report_frequency_week
            ReportFrequency.Month -> R.string.report_settings_report_frequency_month
            ReportFrequency.Year -> R.string.report_settings_report_frequency_year
            ReportFrequency.FiscalYear -> R.string.report_settings_report_frequency_fiscal_year
        }
    )
