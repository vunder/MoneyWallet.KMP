package ru.alexeystarchikov.moneywallet.Reports;

import android.content.SharedPreferences;

import java.util.Date;

import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange;

public class ReportConfiguration {

    public ReportConfiguration(SharedPreferences preferences) {
        mPreferences = preferences;
    }

    private SharedPreferences mPreferences;

    public ReportDateRange getDateRange() {
        return ReportDateRange.values()[mPreferences.getInt(DateRangeName, ReportDateRange.Months3.ordinal())];
    }

    public void getDateRange(Date[] dates) {
        ReportDateRange range = getDateRange();
        if (range == ReportDateRange.Custom) {

        } else {

        }
    }

    public static final String DateRangeName = "DateRangeType";
    public static final String DateRangeStartName = "DateRangeStart";
    public static final String DateRangeEndName = "DateRangeEnd";
}
