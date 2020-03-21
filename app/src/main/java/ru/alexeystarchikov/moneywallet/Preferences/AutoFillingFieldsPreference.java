package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.Context;
import android.util.AttributeSet;

import androidx.preference.DialogPreference;

import ru.alexeystarchikov.moneywallet.R;

public class AutoFillingFieldsPreference extends DialogPreference {
    public AutoFillingFieldsPreference(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    public AutoFillingFieldsPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public AutoFillingFieldsPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public AutoFillingFieldsPreference(Context context) {
        super(context);
    }

    @Override
    public int getDialogLayoutResource() {
        return R.layout.dialog_pref_auto_filling_fields;
    }

    String getValue() {
        return getPersistedString(null);
    }

    void setValue(String value) {
        persistString(value);
    }
}
