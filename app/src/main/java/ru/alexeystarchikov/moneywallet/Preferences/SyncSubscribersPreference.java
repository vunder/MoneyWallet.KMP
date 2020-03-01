package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.Context;
import android.util.AttributeSet;

import androidx.preference.DialogPreference;

import ru.alexeystarchikov.moneywallet.R;

public class SyncSubscribersPreference extends DialogPreference {

    public SyncSubscribersPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public int getDialogLayoutResource() {
        return R.layout.dialog_pref_sync;
    }


    String getValue() {
        return getPersistedString("");
    }

    void setValue(String value) {
        persistString(value);
    }
}
