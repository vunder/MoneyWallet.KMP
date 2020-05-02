package ru.alexeystarchikov.moneywallet;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.SkuDetails;
import com.android.billingclient.api.SkuDetailsParams;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxView;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class AppAboutFragment extends Fragment {
    public static AppAboutFragment newInstance() {
        AppAboutFragment fragment = new AppAboutFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    public AppAboutFragment() {
        // Required empty public constructor
    }

    private Unbinder unbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @BindView(R.id.vk_image)
    ImageView vkImageView;
    @BindView(R.id.purchase_status)
    TextView purchaseStatusTextView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_application_about, container, false);
        RxView.clickEvents(view.findViewById(R.id.email)).doOnNext(x -> {
            final Intent emailIntent = new Intent(android.content.Intent.ACTION_SEND);

            emailIntent.setType("plain/text");
            emailIntent.putExtra(android.content.Intent.EXTRA_EMAIL, new String[]{"wp7apps@mail.ru"});

            emailIntent.putExtra(android.content.Intent.EXTRA_SUBJECT, String.format("#MoneyWallet %s support request", BuildConfig.VERSION_NAME));
            emailIntent.putExtra(android.content.Intent.EXTRA_TEXT, String.format(Locale.getDefault(), "App %s\nAndroid %s SDK%d\n%s, %s", BuildConfig.VERSION_NAME, Build.VERSION.RELEASE, Build.VERSION.SDK_INT, Build.MANUFACTURER, Build.MODEL));

            startActivity(Intent.createChooser(emailIntent, "Send mail..."));
        }).subscribe();

        unbinder = ButterKnife.bind(this, view);

        if (!Locale.getDefault().getLanguage().equals("ru")) {
            vkImageView.setVisibility(View.GONE);
        }

        checkVersionStatus();

        return view;
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @OnClick(R.id.vk_image)
    void vkClick() {
        Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.prefs_app_web_site_vk)));
        startActivity(browserIntent);
    }

    @OnClick(R.id.fb_image)
    void fbClick() {
        Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.prefs_app_web_site_fb)));
        startActivity(browserIntent);
    }

    private void checkVersionStatus() {
        if (getContext() == null)
            return;

        if (PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, false)) {
            payComplete(true);
            purchaseStatusTextView.setText(R.string.prefs_about_purchase_status_true);
        } else {
            payComplete(false);
            createBillingClient();
        }
    }

    private BillingClient billingClient;

    private void createBillingClient() {
        if (getContext() == null)
            return;

        if (billingClient != null) {
            billingClient.endConnection();
        }
        billingClient = BillingClient.newBuilder(getContext())
                .setListener((billingResult, list) -> {
                    boolean purchased = false;
                    if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && list != null) {
                        for (Purchase p : list) {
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
                    payComplete(purchased);
                    if (purchased) {
                        if (getContext() != null) {
                            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
                            preferences.edit()
                                    .putBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, true)
                                    .apply();
                        }
                    }
                })
                .enablePendingPurchases()
                .build();
        billingClient.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(BillingResult billingResult) {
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
                    payComplete(true);
                } else {
                    querySkuDetails();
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
                    if (skuDetails.getSku().equals(PreferencesHelper.PRO_VERSION)) {
                        payComplete(true);
                    }
                }
            }
        });
    }

    private void launchBilling() {
        BillingFlowParams billingFlowParams = BillingFlowParams.newBuilder()
                .setSkuDetails(skuDetailsMap.get(PreferencesHelper.PRO_VERSION))
                .build();
        billingClient.launchBillingFlow(getActivity(), billingFlowParams);
    }

    private void payComplete(boolean completed) {
        if (purchaseStatusTextView == null)
            return;

        purchaseStatusTextView.setText(completed ? R.string.prefs_about_purchase_status_true : R.string.prefs_about_purchase_status_false);
        purchaseStatusTextView.setTextColor(completed
                ? android.R.attr.textColor
                : getContext() != null ? ContextCompat.getColor(getContext(), R.color.colorPrimary) : android.R.attr.textColorPrimary
        );
        if (completed)
            purchaseStatusTextView.setOnClickListener(null);
        else
            purchaseStatusTextView.setOnClickListener(v -> launchBilling());
    }
}
