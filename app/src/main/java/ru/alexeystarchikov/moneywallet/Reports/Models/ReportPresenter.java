package ru.alexeystarchikov.moneywallet.Reports.Models;

import android.arch.lifecycle.ViewModel;

public class ReportPresenter {

    public Class<? extends ViewModel> ReportType;
    public String Name;
    public String Description;
    public String ConfigName;

    public ReportPresenter(Class<? extends ViewModel> type, String name, String description) {
        ReportType = type;
        Name = name;
        Description = description;
    }

    public ReportPresenter(Class<? extends ViewModel> type, String name, String description,
                           String configName) {
        ReportType = type;
        Name = name;
        Description = description;
        ConfigName = configName;
    }

}
