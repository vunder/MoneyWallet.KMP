package ru.alexeystarchikov.moneywallet.Reports.models

import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import java.io.Serializable

class ReportPresenter : Serializable {
    var ReportType: Class<out CustomReportViewModel>
    var Name: String
    var Description: String? = null
    var ConfigName: String? = null

    constructor(type: Class<out CustomReportViewModel>, name: String, description: String?) {
        ReportType = type
        Name = name
        Description = description
    }

    constructor(
        type: Class<out CustomReportViewModel>, name: String, description: String?,
        configName: String?
    ) {
        ReportType = type
        Name = name
        Description = description
        ConfigName = configName
    }
}
