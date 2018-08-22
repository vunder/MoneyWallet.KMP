package ru.alexeystarchikov.moneywallet.Reports;

import android.content.SharedPreferences;

public class ReportConfiguration {

    public ReportConfiguration(SharedPreferences preferences) {
        mPreferences = preferences;
    }

    private SharedPreferences mPreferences;

}
