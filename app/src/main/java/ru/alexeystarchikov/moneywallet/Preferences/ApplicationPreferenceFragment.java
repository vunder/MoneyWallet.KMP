package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;

import androidx.preference.PreferenceFragmentCompat;

import ru.alexeystarchikov.moneywallet.R;

public class ApplicationPreferenceFragment extends PreferenceFragmentCompat {
    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences_application, rootKey);
    }
}
