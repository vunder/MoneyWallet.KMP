package ru.alexeystarchikov.moneywallet.Reports.application

import android.content.Context
import ru.alexeystarchikov.moneywallet.Reports.InMemorySharedPreferences
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter

class ReportConfigLoaderImpl(
    private val context: Context
) : ReportConfigLoader {
    override fun load(type: ReportClassType, configName: String?): ReportConfiguration =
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

    override fun loadPresenter(
        type: ReportClassType,
        configName: String?
    ): ReportPresenter {
        val enumerator = ReportEnumeratorImpl(context)
        return if (configName.isNullOrBlank()) {
            enumerator.getStandardReports().first { it.reportType == type }
        } else {
            enumerator.getCustomReports().first { it.reportType == type && it.configName == configName }
        }
    }

    override fun save(type: ReportClassType, configName: String?, configuration: ReportConfiguration) {
        val reportKey = String.format(
            "Report_%s_%s",
            type.name,
            if (configName.isNullOrBlank()) "Default" else configName
        )
        val preferences = context.getSharedPreferences(
            reportKey,
            Context.MODE_PRIVATE
        )
        configuration.saveTo(preferences)
    }
}