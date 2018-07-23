package ru.alexeystarchikov.moneywallet.Reports.Models;

public class ReportPresenter {

    public String ReportType;
    public String Name;
    public String Description;
    public String ConfigName;

    public ReportPresenter(String type, String name, String description) {
        ReportType = type;
        Name = name;
        Description = description;
    }
}
