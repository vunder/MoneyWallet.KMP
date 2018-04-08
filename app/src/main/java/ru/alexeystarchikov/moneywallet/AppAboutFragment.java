package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.Fragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import com.anjlab.android.iab.v3.BillingProcessor;
import com.anjlab.android.iab.v3.SkuDetails;
import com.anjlab.android.iab.v3.TransactionDetails;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxView;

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
    private List<SkuDetails> donationsDetails;
    private CompositeDisposable compositeDisposable = new CompositeDisposable();
    private ArrayList<String> donationProducts = new ArrayList<>(Arrays.asList("small_donation", "medium_donation", "big_donation"));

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
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_application_about, container, false);

        if (getContext() != null && !BillingProcessor.isIabServiceAvailable(getContext())) {
            view.findViewById(R.id.donations_layout).setVisibility(View.GONE);
        }

        updateDonations(view);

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
            billingProcessor.consumePurchase(productId);
            Toast.makeText(getContext(), "Donation purchased", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onPurchaseHistoryRestored() {

    }

    @Override
    public void onBillingError(int errorCode, @Nullable Throwable error) {

    }

    @Override
    public void onBillingInitialized() {
        donationsDetails = billingProcessor.getPurchaseListingDetails(donationProducts);
        updateDonations(getView());
    }

    private void updateDonations(View view) {
        if (donationsDetails != null && donationsDetails.size() == 3 && view != null) {
            compositeDisposable.clear();

            Button button = view.findViewById(R.id.button_small_donation);
            button.setText(donationsDetails.get(0).priceText);
            compositeDisposable.add(RxView.clickEvents(button).subscribe(o ->
                    billingProcessor.purchase(getActivity(), "small_donation")
            ));

            button = view.findViewById(R.id.button_medium_donation);
            button.setText(donationsDetails.get(1).priceText);
            compositeDisposable.add(RxView.clickEvents(button).subscribe(o ->
                    billingProcessor.purchase(getActivity(), "medium_donation")
            ));

            button = view.findViewById(R.id.button_big_donation);
            button.setText(donationsDetails.get(2).priceText);
            compositeDisposable.add(RxView.clickEvents(button).subscribe(o ->
                    billingProcessor.purchase(getActivity(), "big_donation")
            ));
        }
    }
}
