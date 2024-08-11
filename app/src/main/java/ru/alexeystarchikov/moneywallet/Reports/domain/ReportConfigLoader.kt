package ru.alexeystarchikov.moneywallet.Reports.domain

import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration

interface ReportConfigLoader {
    fun load(type: ReportClassType, name: String): ReportConfiguration
}