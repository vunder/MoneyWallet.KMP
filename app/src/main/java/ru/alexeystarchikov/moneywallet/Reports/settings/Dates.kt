package ru.alexeystarchikov.moneywallet.Reports.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import java.text.DateFormat
import java.util.Date

@Composable
fun getReportDatesSettingsValue(dateRange: ReportDateRange, configuration: ReportConfiguration) =
    when (dateRange) {
        ReportDateRange.Months1 -> stringResource(R.string.report_settings_dates_month1)
        ReportDateRange.PrevMonth -> stringResource(R.string.report_settings_dates_prev_month)
        ReportDateRange.Months3 -> stringResource(R.string.report_settings_dates_months3)
        ReportDateRange.HalfYear -> stringResource(R.string.report_settings_dates_half_year)
        ReportDateRange.Year -> stringResource(R.string.report_settings_dates_year)
        ReportDateRange.FiscalYear -> stringResource(R.string.report_settings_dates_fiscal_year)
        ReportDateRange.AllTheTime -> stringResource(R.string.report_settings_dates_all_the_time)
        ReportDateRange.Custom -> {
            val dates = arrayOfNulls<Date>(2)
            configuration.getDateRange(dates, dateRange)
            val dateFormat = DateFormat.getDateInstance(DateFormat.DEFAULT)
            String.format(
                "%s - %s",
                dateFormat.format(dates[0]!!),
                dateFormat.format(dates[1]!!)
            )
        }
    }
