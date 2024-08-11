package ru.alexeystarchikov.moneywallet.Reports.application

import android.content.Context
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigLoader

class ReportConfigLoaderImpl(
    private val context: Context
) : ReportConfigLoader {
    override fun load(type: ReportClassType, name: String): ReportConfiguration {
        TODO("Not yet implemented")
    }
}