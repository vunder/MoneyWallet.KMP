package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.Context;
import android.util.AttributeSet;

import androidx.preference.DialogPreference;

import ru.alexeystarchikov.moneywallet.R;

public class DatabaseResetPreference extends DialogPreference {

    public DatabaseResetPreference(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    public DatabaseResetPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public DatabaseResetPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public DatabaseResetPreference(Context context) {
        super(context);
    }

    @Override
    public int getDialogLayoutResource() {
        return R.layout.dialog_pref_clear_database;
    }

    String getValue() {
        return getPersistedString(null);
    }

    void setValue(String value) {
        persistString(value);
    }
}
