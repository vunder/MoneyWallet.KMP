package ru.alexeystarchikov.moneywallet.Preferences;

import android.annotation.SuppressLint;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreference;

import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class TransactionsPreferenceFragment extends PreferenceFragmentCompat
        implements SharedPreferences.OnSharedPreferenceChangeListener {
    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences_transactions, rootKey);
    }

    @Override
    public void onDisplayPreferenceDialog(Preference preference) {
        DialogFragment dialogFragment = null;
        if (preference instanceof AutoFillingFieldsPreference) {
            // Create a new instance of TimePreferenceDialogFragment with the key of the related
            // Preference
            dialogFragment = AutoFillingFieldsPreferenceDialogFragmentCompat.newInstance(preference.getKey());
        } else if (preference instanceof FnsLoginPreference) {
            // Create a new instance of TimePreferenceDialogFragment with the key of the related
            // Preference
            dialogFragment = FnsLoginPreferenceDialogFragmentCompat.Companion.newInstance(preference.getKey());
        }

        if (dialogFragment != null) {
            // The dialog was created (it was one of our custom Preferences), show the dialog for it
            dialogFragment.setTargetFragment(this, 0);
            dialogFragment.show(getParentFragmentManager(), "android.support.v7.preference" +
                    ".PreferenceFragment.DIALOG");
        } else {
            // Dialog creation could not be handled here. Try with the super method.
            super.onDisplayPreferenceDialog(preference);
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SharedPreferences sharedPreferences = getPreferenceScreen().getSharedPreferences();
        if (!(sharedPreferences.contains(PreferencesHelper.FNS_LK_LOGIN) || sharedPreferences.contains(PreferencesHelper.FNS_LK_PASSWORD))) {
            SwitchPreference preference = findPreference(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT);
            if (preference != null)
                preference.setChecked(false);
            scrollToPreference(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT);
            sharedPreferences.edit().putBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, false).apply();
        }
    }

    @SuppressLint("RestrictedApi")
    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        if (preference.getKey().equals(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT)) {
            SharedPreferences sharedPreferences = getPreferenceScreen().getSharedPreferences();
            sharedPreferences.unregisterOnSharedPreferenceChangeListener(this);
            sharedPreferences.registerOnSharedPreferenceChangeListener(this);
            if (sharedPreferences.getBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, false) && !(sharedPreferences.contains(PreferencesHelper.FNS_LK_LOGIN) || sharedPreferences.contains(PreferencesHelper.FNS_LK_PASSWORD))) {
                Preference p = findPreference("fns_login_key");
                if (p != null)
                    p.performClick();
            }
        }
        return super.onPreferenceTreeClick(preference);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        getPreferenceScreen().getSharedPreferences().unregisterOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (!(sharedPreferences.contains(PreferencesHelper.FNS_LK_LOGIN) || sharedPreferences.contains(PreferencesHelper.FNS_LK_PASSWORD))) {
            SwitchPreference preference = findPreference(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT);
            if (preference != null)
                preference.setChecked(false);
            sharedPreferences.unregisterOnSharedPreferenceChangeListener(this);
        }
    }
}
