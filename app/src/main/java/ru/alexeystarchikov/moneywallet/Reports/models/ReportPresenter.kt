package ru.alexeystarchikov.moneywallet.Reports.models

import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel

class ReportPresenter {
    var ReportType: Class<out CustomReportViewModel>
    var Name: String
    var Description: String? = null
    var ConfigName: String? = null

    constructor(type: Class<out CustomReportViewModel>, name: String, description: String?) {
        ReportType = type
        Name = name
        Description = description
    }

    constructor(type: Class<out CustomReportViewModel>, name: String, description: String?,
                configName: String?) {
        ReportType = type
        Name = name
        Description = description
        ConfigName = configName
    }

    override fun equals(other: Any?): Boolean {
        if (super.equals(other)) return true
        val otherPresenter = other as ReportPresenter?
        return ReportType == otherPresenter?.ReportType
                && Name == otherPresenter.Name
                && Description == otherPresenter.Description
                && ConfigName == otherPresenter.ConfigName
    }

    override fun hashCode(): Int = super.hashCode()
}
