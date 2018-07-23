package ru.alexeystarchikov.moneywallet.Reports.Models;

public class ReportPresenter {

    public Class ReportType;
    public String Name;
    public String Description;
    public String ConfigName;

    public ReportPresenter(Class type, String name, String description) {
        ReportType = type;
        Name = name;
        Description = description;
    }

}
