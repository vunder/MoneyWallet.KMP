package ru.alexeystarchikov.moneywallet.helpers;

import android.app.Activity;
import android.content.SharedPreferences;
import android.widget.Toast;

import androidx.annotation.Nullable;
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

public class BillingHelper implements PurchasesUpdatedListener {
    public interface OnPurchaseListener {
        void onPurchase(boolean purchased);
    }

    private Activity activity;
    private OnPurchaseListener purchaseListener;
    private BillingClient billingClient;

    public BillingHelper(Activity activity) {
        this.activity = activity;
    }

    public BillingHelper setOnPurchaseListener(OnPurchaseListener listener) {
        this.purchaseListener = listener;
        return this;
    }

    public void purchaseProVersion() {
        createBillingClient();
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
                    Toast.makeText(activity, "Purchased " + sku + " product", Toast.LENGTH_LONG).show();
                }
            }
        } else if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
            purchased = true;
        }
        if (purchased) {
            payComplete();
        } else {
            raiseListener(false);
            destroyBillingClient();
        }
    }

    private void createBillingClient() {
        destroyBillingClient();
        billingClient = BillingClient.newBuilder(activity)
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
                    error("purchase error " + billingResult.getDebugMessage());
                }
            }

            @Override
            public void onBillingServiceDisconnected() {
                Toast.makeText(activity, "billing disconnected", Toast.LENGTH_SHORT).show();
                destroyBillingClient();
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
            } else {
                error("Error while getting sku details " + billingResult.getDebugMessage());
            }
        });
    }

    private void launchBilling() {
        BillingFlowParams billingFlowParams = BillingFlowParams.newBuilder()
                .setSkuDetails(skuDetailsMap.get(PreferencesHelper.PRO_VERSION))
                .build();
        billingClient.launchBillingFlow(activity, billingFlowParams);
    }

    private void payComplete() {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(activity);
        preferences.edit()
                .putBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, true)
                .apply();
        raiseListener(true);
        destroyBillingClient();
    }

    private void error(String message) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
        raiseListener(false);
        destroyBillingClient();
    }

    private void destroyBillingClient() {
        if (billingClient == null)
            return;

        billingClient.endConnection();
        billingClient = null;
    }

    private void raiseListener(boolean purchased) {
        if (purchaseListener != null)
            purchaseListener.onPurchase(purchased);
    }
}
