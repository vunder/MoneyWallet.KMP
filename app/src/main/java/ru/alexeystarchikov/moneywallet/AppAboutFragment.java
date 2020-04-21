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

import java.util.Locale;

import androidx.fragment.app.Fragment;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxView;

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

        return view;
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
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
}
