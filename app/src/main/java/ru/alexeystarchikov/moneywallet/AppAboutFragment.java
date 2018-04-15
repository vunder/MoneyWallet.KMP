package ru.alexeystarchikov.moneywallet;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.Fragment;
import android.support.v7.app.AppCompatActivity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import com.anjlab.android.iab.v3.BillingProcessor;
import com.anjlab.android.iab.v3.Constants;
import com.anjlab.android.iab.v3.SkuDetails;
import com.anjlab.android.iab.v3.TransactionDetails;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

import io.reactivex.disposables.CompositeDisposable;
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
    private CompositeDisposable compositeDisposable = new CompositeDisposable();
    private ArrayList<String> donationProducts = new ArrayList<>(
            Arrays.asList(
                    PreferencesHelper.SMALL_DONATION,
                    PreferencesHelper.MEDIUM_DONATION,
                    PreferencesHelper.BIG_DONATION
            )
    );

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getContext() != null && BillingProcessor.isIabServiceAvailable(getContext())) {
            billingProcessor = new BillingProcessor(getContext(), BuildConfig.GooglePlayLicenseKey, this);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, Bundle savedInstanceState) {
        setHasOptionsMenu(true);

        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_application_about, container, false);

        if (getContext() != null && !BillingProcessor.isIabServiceAvailable(getContext())) {
            view.findViewById(R.id.donations_layout).setVisibility(View.GONE);
        }

        updateDonations(view);

        compositeDisposable.add(RxView.clickEvents(view.findViewById(R.id.imageView2)).subscribe(o -> {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.prefs_app_web_site)));
            startActivity(browserIntent);
        }));

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            //activity.setSupportActionBar(toolbar);
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }
        }

        return view;
    }

    @Override
    public void onDestroy() {
        if (billingProcessor != null) {
            billingProcessor.release();
        }
        compositeDisposable.dispose();
        super.onDestroy();
    }

    @Override
    public void onProductPurchased(@NonNull String productId, @Nullable TransactionDetails details) {
        if (donationProducts.contains(productId)) {
            if (billingProcessor.consumePurchase(productId)) {
                if (donationsDetails.containsKey(productId)) {
                    Toast.makeText(getContext(), String.format("Donation %s purchased", donationsDetails.get(productId).priceText), Toast.LENGTH_LONG).show();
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
            updateDonations(getView());
        } else {
            View view = getView();
            if (view != null)
                view.findViewById(R.id.donations_layout).setVisibility(View.GONE);
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                if (getActivity() != null) {
                    getActivity().onBackPressed();
                }
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (billingProcessor == null || !billingProcessor.handleActivityResult(requestCode, resultCode, data)) {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    private void updateDonations(View view) {
        if (donationsDetails != null && donationsDetails.size() == 3 && view != null) {
            compositeDisposable.clear();

            Button button = view.findViewById(R.id.button_small_donation);
            button.setText(donationsDetails.get(PreferencesHelper.SMALL_DONATION).priceText);
            compositeDisposable.add(RxView.clickEvents(button).subscribe(o ->
                    billingProcessor.purchase(getActivity(), PreferencesHelper.SMALL_DONATION)
            ));

            button = view.findViewById(R.id.button_medium_donation);
            button.setText(donationsDetails.get(PreferencesHelper.MEDIUM_DONATION).priceText);
            compositeDisposable.add(RxView.clickEvents(button).subscribe(o ->
                    billingProcessor.purchase(getActivity(), PreferencesHelper.MEDIUM_DONATION)
            ));

            button = view.findViewById(R.id.button_big_donation);
            button.setText(donationsDetails.get(PreferencesHelper.BIG_DONATION).priceText);
            compositeDisposable.add(RxView.clickEvents(button).subscribe(o ->
                    billingProcessor.purchase(getActivity(), PreferencesHelper.BIG_DONATION)
            ));
        }
    }
}
