package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;

import androidx.preference.PreferenceFragmentCompat;

import ru.alexeystarchikov.moneywallet.R;

public class AnalyticsPreferenceFragment extends PreferenceFragmentCompat {
    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences_analytics, rootKey);
    }

//    @Override
//    public void onDisplayPreferenceDialog(Preference preference) {
//        DialogFragment dialogFragment = null;
//        if (preference instanceof IntListPreference) {
//            // Create a new instance of IntListPreferenceDialogFragmentCompat with the key of the related
//            // Preference
//            dialogFragment = IntListPreferenceDialogFragmentCompat.newInstance(preference.getKey());
//        }
//        if (dialogFragment != null) {
//            // The dialog was created (it was one of our custom Preferences), show the dialog for it
//            dialogFragment.setTargetFragment(this, 0);
//            dialogFragment.show(getParentFragmentManager(), "android.support.v7.preference" +
//                    ".PreferenceFragment.DIALOG");
//        } else {
//            // Dialog creation could not be handled here. Try with the super method.
//            super.onDisplayPreferenceDialog(preference);
//        }
//    }
}
