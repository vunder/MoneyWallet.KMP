package ru.alexeystarchikov.moneywallet.Reports.Models;

import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;

public class ReportPresenter {

    public Class<? extends CustomReportViewModel> ReportType;
    public String Name;
    public String Description;
    public String ConfigName;

    public ReportPresenter(Class<? extends CustomReportViewModel> type, String name, String description) {
        ReportType = type;
        Name = name;
        Description = description;
    }

    public ReportPresenter(Class<? extends CustomReportViewModel> type, String name, String description,
                           String configName) {
        ReportType = type;
        Name = name;
        Description = description;
        ConfigName = configName;
    }

}
