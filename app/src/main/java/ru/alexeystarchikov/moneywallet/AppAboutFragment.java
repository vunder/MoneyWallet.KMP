package ru.alexeystarchikov.moneywallet;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import com.anjlab.android.iab.v3.BillingProcessor;
import com.anjlab.android.iab.v3.Constants;
import com.anjlab.android.iab.v3.SkuDetails;
import com.anjlab.android.iab.v3.TransactionDetails;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxView;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class AppAboutFragment extends Fragment
        implements BillingProcessor.IBillingHandler {

    public static AppAboutFragment newInstance() {
        AppAboutFragment fragment = new AppAboutFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    public AppAboutFragment() {
        // Required empty public constructor
    }

    private BillingProcessor billingProcessor;
    private HashMap<String, SkuDetails> donationsDetails = new HashMap<>();
    private ArrayList<String> donationProducts = new ArrayList<>(
            Arrays.asList(
                    PreferencesHelper.SMALL_DONATION,
                    PreferencesHelper.MEDIUM_DONATION,
                    PreferencesHelper.BIG_DONATION
            )
    );
    private Unbinder unbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getContext() != null && BillingProcessor.isIabServiceAvailable(getContext())) {
            billingProcessor = new BillingProcessor(getContext(), BuildConfig.GooglePlayLicenseKey, this);
        }
    }

    @BindView(R.id.button_small_donation)
    Button smallDonationButton;
    @BindView(R.id.button_medium_donation)
    Button mediumDonationButton;
    @BindView(R.id.button_big_donation)
    Button bigDonationButton;
    @BindView(R.id.vk_image)
    ImageView vkImageView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, Bundle savedInstanceState) {
        setHasOptionsMenu(true);

        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_application_about, container, false);
        RxView.clickEvents(view.findViewById(R.id.author)).doOnNext(x -> {
            /* Create the Intent */
            final Intent emailIntent = new Intent(android.content.Intent.ACTION_SEND);

            /* Fill it with Data */
            emailIntent.setType("plain/text");
            emailIntent.putExtra(android.content.Intent.EXTRA_EMAIL, new String[]{"wp7apps@mail.ru"});

            emailIntent.putExtra(android.content.Intent.EXTRA_SUBJECT, String.format("#MoneyWallet %s support request", BuildConfig.VERSION_NAME));
            emailIntent.putExtra(android.content.Intent.EXTRA_TEXT, String.format(Locale.getDefault(), "App %s\nAndroid %s SDK%d\n%s, %s", BuildConfig.VERSION_NAME, Build.VERSION.RELEASE, Build.VERSION.SDK_INT, Build.MANUFACTURER, Build.MODEL));

            /* Send it off to the Activity-Chooser */
            startActivity(Intent.createChooser(emailIntent, "Send mail..."));
        }).subscribe();

        unbinder = ButterKnife.bind(this, view);

        if (!Locale.getDefault().getLanguage().equals("ru")) {
            vkImageView.setVisibility(View.GONE);
        }

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            if (!BillingProcessor.isIabServiceAvailable(activity)) {
                view.findViewById(R.id.android_donations).setVisibility(View.GONE);
            }
        }
        updateDonations();

        return view;
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        if (billingProcessor != null) {
            billingProcessor.release();
        }
        super.onDestroy();
    }

    @Override
    public void onProductPurchased(@NonNull String productId, @Nullable TransactionDetails details) {
        if (donationProducts.contains(productId)) {
            if (billingProcessor.consumePurchase(productId)) {
                if (donationsDetails.containsKey(productId)) {
                    SkuDetails skuDetails = donationsDetails.get(productId);
                    Toast.makeText(getContext(), String.format("Donation %s purchased", skuDetails != null ? skuDetails.priceText : "<unknown>"), Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(getContext(), String.format("Product %s purchased", productId), Toast.LENGTH_LONG).show();
                }
            } else {
                Toast.makeText(getContext(), String.format("Error consuming %s product", productId), Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public void onPurchaseHistoryRestored() {

    }

    @Override
    public void onBillingError(int errorCode, @Nullable Throwable error) {
        if (errorCode != Constants.BILLING_RESPONSE_RESULT_SERVICE_UNAVAILABLE &&
                errorCode != Constants.BILLING_RESPONSE_RESULT_DEVELOPER_ERROR) {
            Toast.makeText(getContext(), "Purchase error " + errorCode, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onBillingInitialized() {
        List<SkuDetails> details = billingProcessor.getPurchaseListingDetails(donationProducts);
        donationsDetails.clear();
        if (details != null) {
            for (SkuDetails skuDetails : details) {
                donationsDetails.put(skuDetails.productId, skuDetails);
            }
            updateDonations();
        } else {
            View view = getView();
            if (view != null)
                view.findViewById(R.id.android_donations).setVisibility(View.GONE);
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (billingProcessor == null || !billingProcessor.handleActivityResult(requestCode, resultCode, data)) {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    @OnClick(R.id.button_small_donation)
    void smallDonationClick() {
        billingProcessor.purchase(getActivity(), PreferencesHelper.SMALL_DONATION);
    }

    @OnClick(R.id.button_medium_donation)
    void mediumDonationClick() {
        billingProcessor.purchase(getActivity(), PreferencesHelper.MEDIUM_DONATION);
    }

    @OnClick(R.id.button_big_donation)
    void bigDonationClick() {
        billingProcessor.purchase(getActivity(), PreferencesHelper.BIG_DONATION);
    }

    @OnClick(R.id.payPal)
    void payPalClick() {
        Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.paypal.me/moneywallet"));
        startActivity(browserIntent);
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

    private void updateDonations() {
        if (unbinder == null)
            return;
        SkuDetails smallDetails = donationsDetails.get(PreferencesHelper.SMALL_DONATION);
        if (smallDetails != null && smallDonationButton != null) {
            smallDonationButton.setText(smallDetails.priceText);
        }
        SkuDetails mediumDetails = donationsDetails.get(PreferencesHelper.MEDIUM_DONATION);
        if (mediumDetails != null && mediumDonationButton != null) {
            mediumDonationButton.setText(mediumDetails.priceText);
        }
        SkuDetails bigDetails = donationsDetails.get(PreferencesHelper.BIG_DONATION);
        if (bigDetails != null && bigDonationButton != null) {
            bigDonationButton.setText(bigDetails.priceText);
        }
    }
}
