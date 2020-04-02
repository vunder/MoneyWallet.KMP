package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;

import com.anjlab.android.iab.v3.BillingProcessor;
import com.anjlab.android.iab.v3.Constants;
import com.anjlab.android.iab.v3.TransactionDetails;

import ru.alexeystarchikov.moneywallet.BuildConfig;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class SettingsFragment extends PreferenceFragmentCompat implements BillingProcessor.IBillingHandler {
    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.app_preferences, rootKey);
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.N_MR1) {
            Preference preference = findPreference("links_key");
            if (preference != null) {
                preference.setVisible(false);
            }
        }
        if (getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            //Do not add "purchase" is case there is no info in options
            //It means that purchase history processing failed in the main activity
            if (preferences.contains(PreferencesHelper.PRO_VERSION_AVAILABILITY) &&
                    !preferences.getBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, false) &&
                    BillingProcessor.isIabServiceAvailable(getContext())) {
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
                    billingProcessor = new BillingProcessor(getContext(), BuildConfig.GooglePlayLicenseKey, this);
                }
            }
        } else if (preference.getTitle() == getString(R.string.prefs_synchronization)) {
            if (getContext() != null) {
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
                if (!BuildConfig.DEBUG && !preferences.getBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, false)) {
                    new AlertDialog.Builder(getContext())
                            .setMessage(R.string.prefs_purchase_unlock_sync)
                            .setTitle(R.string.prefs_purchase_unlock_title)
                            .setPositiveButton(R.string.dialog_purchase, (dialogInterface, what) -> billingProcessor = new BillingProcessor(getContext(), BuildConfig.GooglePlayLicenseKey, this))
                            .setNegativeButton(R.string.dialog_no, null)
                            .show();
                }
            }
        }
        return super.onPreferenceTreeClick(preference);
    }

    private BillingProcessor billingProcessor;

    @Override
    public void onDestroy() {
        if (billingProcessor != null) {
            billingProcessor.release();
        }
        super.onDestroy();
    }

    @Override
    public void onBillingInitialized() {
        if (!billingProcessor.purchase(getActivity(), PreferencesHelper.PRO_VERSION))
            Toast.makeText(getContext(), "purchase error", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBillingError(int errorCode, @Nullable Throwable error) {
        if (errorCode == Constants.BILLING_RESPONSE_RESULT_ITEM_ALREADY_OWNED) {
            if (getContext() != null) {
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
                preferences.edit()
                        .putBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, true)
                        .apply();
            }
        } else if (errorCode == Constants.BILLING_ERROR_FAILED_TO_INITIALIZE_PURCHASE) {
            Toast.makeText(getContext(), "Failed to initialize purchase " + errorCode, Toast.LENGTH_LONG).show();
        } else if (errorCode != Constants.BILLING_RESPONSE_RESULT_SERVICE_UNAVAILABLE &&
                errorCode != Constants.BILLING_RESPONSE_RESULT_DEVELOPER_ERROR) {
            Toast.makeText(getContext(), "Purchase error " + errorCode, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onProductPurchased(String productId, TransactionDetails details) {
        if (productId.equals(PreferencesHelper.PRO_VERSION)) {
            if (getContext() != null) {
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
                preferences.edit().putBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, true).apply();
            }
        } else {
            Toast.makeText(getContext(), "Purchased " + productId + " product", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onPurchaseHistoryRestored() {
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        if (billingProcessor == null || !billingProcessor.handleActivityResult(requestCode, resultCode, data)) {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }
}
