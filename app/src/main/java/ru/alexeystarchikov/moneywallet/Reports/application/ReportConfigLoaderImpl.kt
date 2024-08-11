package ru.alexeystarchikov.moneywallet.Reports.application

import android.content.Context
import ru.alexeystarchikov.moneywallet.Reports.InMemorySharedPreferences
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigLoader

class ReportConfigLoaderImpl(
    private val context: Context
) : ReportConfigLoader {
    override fun load(type: Class<out CustomReportViewModel>, configName: String?): ReportConfiguration =
        ReportConfiguration(
            InMemorySharedPreferences.fromSharedPreferences(
                context.getSharedPreferences(
                    String.format(
                        "Report_%s_%s",
                        type.name,
                        if (configName.isNullOrBlank()) "Default" else configName
                    ),
                    Context.MODE_PRIVATE
                )
            )
        )
}