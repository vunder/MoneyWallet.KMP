package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;

import androidx.preference.PreferenceFragmentCompat;

import ru.alexeystarchikov.moneywallet.R;

public class SynchronizationPreferenceFragment extends PreferenceFragmentCompat {
    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        addPreferencesFromResource(R.xml.preferences_synchronization);
    }
}
