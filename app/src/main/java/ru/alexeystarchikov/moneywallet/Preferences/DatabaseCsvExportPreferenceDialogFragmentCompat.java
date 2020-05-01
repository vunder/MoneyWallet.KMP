package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;

import androidx.preference.PreferenceDialogFragmentCompat;

public class DatabaseCsvExportPreferenceDialogFragmentCompat extends PreferenceDialogFragmentCompat {
    static DatabaseCsvExportPreferenceDialogFragmentCompat newInstance(String key) {
        final DatabaseCsvExportPreferenceDialogFragmentCompat fragment = new DatabaseCsvExportPreferenceDialogFragmentCompat();
        final Bundle b = new Bundle(1);
        b.putString(ARG_KEY, key);
        fragment.setArguments(b);

        return fragment;
    }

    @Override
    public void onDialogClosed(boolean positiveResult) {

    }
}
