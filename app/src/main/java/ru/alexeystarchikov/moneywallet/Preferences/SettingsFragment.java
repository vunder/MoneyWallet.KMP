package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;

import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.SkuDetails;
import com.android.billingclient.api.SkuDetailsParams;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ru.alexeystarchikov.moneywallet.BuildConfig;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class SettingsFragment extends PreferenceFragmentCompat implements PurchasesUpdatedListener {
    private BillingClient billingClient;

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

    @Override
    public void onDestroy() {
        if (billingClient != null) {
            billingClient.endConnection();
        }
        super.onDestroy();
    }

    @Override
    public void onPurchasesUpdated(BillingResult billingResult, @Nullable List<Purchase> purchases) {
        boolean purchased = false;
        if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (Purchase p : purchases) {
                String sku = p.getSku();
                if (sku.equals(PreferencesHelper.PRO_VERSION)) {
                    purchased = true;
                    break;
                } else {
                    Toast.makeText(getContext(), "Purchased " + sku + " product", Toast.LENGTH_LONG).show();
                }
            }
        } else if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
            purchased = true;
        }
        if (purchased) {
            payComplete();
        } else {
            Preference preference = findPreference("purchase_pro_version");
            if (preference != null)
                preference.setEnabled(true);
        }
    }

    private void createBillingClient() {
        if (getContext() == null)
            return;

        Preference preference = findPreference("purchase_pro_version");
        if (preference != null) {
            preference.setEnabled(false);
        }

        if (billingClient != null) {
            billingClient.endConnection();
        }
        billingClient = BillingClient.newBuilder(getContext())
                .setListener(this)
                .enablePendingPurchases()
                .build();
        billingClient.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(BillingResult billingResult) {
                if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                    boolean purchased = false;
                    Purchase.PurchasesResult purchasesResult = billingClient.queryPurchases(BillingClient.SkuType.INAPP);
                    if (purchasesResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                        List<Purchase> purchases = purchasesResult.getPurchasesList();
                        for (Purchase p : purchases) {
                            String sku = p.getSku();
                            if (sku.equals(PreferencesHelper.PRO_VERSION)) {
                                purchased = p.isAcknowledged();
                                break;
                            }
                        }
                    }
                    if (purchased) {
                        payComplete();
                    } else {
                        querySkuDetails();
                    }
                } else {
                    Toast.makeText(getContext(), "purchase error " + billingResult.getDebugMessage(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onBillingServiceDisconnected() {
//                billingClient.startConnection(this);
            }
        });
    }

    private Map<String, SkuDetails> skuDetailsMap = new HashMap<>();

    private void querySkuDetails() {
        SkuDetailsParams.Builder skuDetailsParamsBuilder = SkuDetailsParams.newBuilder();
        List<String> skuList = new ArrayList<>();
        skuList.add(PreferencesHelper.PRO_VERSION);
        skuDetailsParamsBuilder.setSkusList(skuList).setType(BillingClient.SkuType.INAPP);
        billingClient.querySkuDetailsAsync(skuDetailsParamsBuilder.build(), (billingResult, list) -> {
            if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                for (SkuDetails skuDetails : list) {
                    skuDetailsMap.put(skuDetails.getSku(), skuDetails);
                }
                launchBilling();
            }
        });
    }

    private void launchBilling() {
        BillingFlowParams billingFlowParams = BillingFlowParams.newBuilder()
                .setSkuDetails(skuDetailsMap.get(PreferencesHelper.PRO_VERSION))
                .build();
        billingClient.launchBillingFlow(getActivity(), billingFlowParams);
    }

    private void payComplete() {
        Preference preference = findPreference("purchase_pro_version");
        if (preference != null) {
            preference.setVisible(false);
        }
        if (getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            preferences.edit()
                    .putBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, true)
                    .apply();
        }
    }
}
