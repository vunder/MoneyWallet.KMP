package ru.alexeystarchikov.moneywallet.Reports;

import android.content.SharedPreferences;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange;

public class ReportConfiguration {

    public ReportConfiguration(SharedPreferences preferences) {
        mPreferences = preferences;
    }

    private SharedPreferences mPreferences;

    public ReportDateRange getDateRange() {
        return ReportDateRange.values()[mPreferences.getInt(DateRangeName, ReportDateRange.Months3.ordinal())];
    }

    public boolean isAllTheTime() {
        return  getDateRange() == ReportDateRange.AllTheTime;
    }

    public void getDateRange(Date[] dates) {
        ReportDateRange range = getDateRange();
        if (range == ReportDateRange.Custom) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            try {
                dates[0] = sdf.parse(mPreferences.getString(DateRangeStartName, ""));
                dates[1] = sdf.parse(mPreferences.getString(DateRangeEndName, ""));
            } catch (ParseException e) {
                e.printStackTrace();
            }
        } else {
            getDateRange().getDates(dates);
        }
    }

    public static final String DateRangeName = "DateRangeType";
    public static final String DateRangeStartName = "DateRangeStart";
    public static final String DateRangeEndName = "DateRangeEnd";
}
