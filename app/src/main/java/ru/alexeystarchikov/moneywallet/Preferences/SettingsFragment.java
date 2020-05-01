package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;

import ru.alexeystarchikov.moneywallet.BuildConfig;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class SettingsFragment extends PreferenceFragmentCompat {
    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.app_preferences, rootKey);
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.N_MR1) {
            Preference preference = findPreference("shortcuts_key");
            if (preference != null) {
                preference.setVisible(false);
            }
        }
        if (getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            //Do not add "purchase" is case there is no info in options
            //It means that purchase history processing failed in the main activity
            if (!preferences.getBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, false)) {
                addPreferencesFromResource(R.xml.app_purchase);
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (getActivity() != null) {
            getActivity().setTitle(R.string.prefs_activity_title);
        }
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        if (preference.getTitle() == getString(R.string.prefs_purchase)) {
            if (getContext() != null) {
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
                if (preferences.getBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, false)) {
                    Toast.makeText(getContext(), "Already bought this", Toast.LENGTH_SHORT).show();
                } else {
                    createBillingClient();
                }
            }
        } else if (preference.getTitle() == getString(R.string.prefs_synchronization)) {
            if (getContext() != null) {
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
                if (!BuildConfig.DEBUG && !preferences.getBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, false)) {
                    new AlertDialog.Builder(getContext())
                            .setMessage(R.string.prefs_purchase_unlock_sync)
                            .setTitle(R.string.prefs_purchase_unlock_title)
                            .setPositiveButton(R.string.dialog_purchase, (dialogInterface, what) -> createBillingClient())
                            .setNegativeButton(R.string.dialog_no, null)
                            .show();
                }
            }
        }
        return super.onPreferenceTreeClick(preference);
    }

    private void createBillingClient() {
        Preference preference = findPreference("purchase_pro_version");
        if (preference != null) {
            preference.setEnabled(false);
        }

        new BillingHelper(getActivity())
                .setOnPurchaseListener(x -> {
                    Preference p = findPreference("purchase_pro_version");
                    if (p != null) {
                        if (x)
                            p.setVisible(false);
                        else
                            p.setEnabled(true);
                    }
                })
                .purchaseProVersion();
    }
}
