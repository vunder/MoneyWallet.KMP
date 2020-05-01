package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.Context;
import android.util.AttributeSet;

import androidx.preference.DialogPreference;

import ru.alexeystarchikov.moneywallet.R;

public class DatabaseCsvExportPreference extends DialogPreference {
    public DatabaseCsvExportPreference(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    public DatabaseCsvExportPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public DatabaseCsvExportPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public DatabaseCsvExportPreference(Context context) {
        super(context);
    }

    @Override
    public int getDialogLayoutResource() {
        return R.layout.dialog_pref_export_csv;
    }
}
