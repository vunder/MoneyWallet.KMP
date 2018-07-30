package ru.alexeystarchikov.moneywallet;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.design.widget.BottomNavigationView;
import android.support.v4.app.Fragment;
import android.support.v4.app.FragmentManager;
import android.support.v4.app.FragmentTransaction;
import android.support.v4.app.TaskStackBuilder;
import android.support.v7.app.AppCompatActivity;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.anjlab.android.iab.v3.BillingProcessor;
import com.anjlab.android.iab.v3.Constants;
import com.anjlab.android.iab.v3.TransactionDetails;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;

import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Preferences.SettingsActivity;
import ru.alexeystarchikov.moneywallet.Reports.ReportsActivity;
import ru.alexeystarchikov.moneywallet.Services.TransactionsSynchronizationService;
import ru.alexeystarchikov.moneywallet.Services.TransactionsWatcherService;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper;
import ru.alexeystarchikov.moneywallet.helpers.PermissionsHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class MainActivity extends AppCompatActivity
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    private static final String SELECTED_TAB_ID = "SELECTED_TAB_ID";

    @Inject
    MoneyWalletDatabase mDatabase;
    private BillingProcessor billingProcessor;

    private boolean changeCurrentTab(int id) {
        switch (id) {
            case R.id.main_navigation_review:
                getSupportFragmentManager()
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_EXIT_MASK)
                        .replace(R.id.fragment_container_main, ReviewFragment.newInstance())
                        .setTransition(FragmentTransaction.TRANSIT_ENTER_MASK)
                        .commit();
                return true;
            case R.id.main_navigation_accounts:
                getSupportFragmentManager()
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_EXIT_MASK)
                        .replace(R.id.fragment_container_main, AccountListFragment.newInstance())
                        .setTransition(FragmentTransaction.TRANSIT_ENTER_MASK)
                        .commit();
                return true;
            case R.id.main_navigation_budgets:
                getSupportFragmentManager()
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_EXIT_MASK)
                        .replace(R.id.fragment_container_main, BudgetListFragment.newInstance())
                        .setTransition(FragmentTransaction.TRANSIT_ENTER_MASK)
                        .commit();
                return true;
            case R.id.main_navigation_schedule:
                getSupportFragmentManager()
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_EXIT_MASK)
                        .replace(R.id.fragment_container_main, ScheduledTransactionListFragment.newInstance())
                        .setTransition(FragmentTransaction.TRANSIT_ENTER_MASK)
                        .commit();
                return true;
        }
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ((App) getApplication()).getAppComponent().inject(this);

        //Start services
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            startService(new Intent(this, TransactionsWatcherService.class));
            startService(new Intent(this, TransactionsSynchronizationService.class));
        } else {
            startForegroundService(new Intent(this, TransactionsWatcherService.class));
            startForegroundService(new Intent(this, TransactionsSynchronizationService.class));
        }

        PreferencesHelper.fillDefaultValues(getApplicationContext());
        AppThemeHelper.changeTheme(this);
        AppLanguageHelper.changeLanguage(this);

        setContentView(R.layout.activity_main);

        PreferenceManager.getDefaultSharedPreferences(getApplicationContext())
                .registerOnSharedPreferenceChangeListener(this);

        BottomNavigationView navigation = findViewById(R.id.main_navigation);
        navigation.setOnNavigationItemSelectedListener(menuItem -> changeCurrentTab(menuItem.getItemId()));

        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(SELECTED_TAB_ID)) {
                changeCurrentTab(savedInstanceState.getInt(SELECTED_TAB_ID));
            }
        }
        if (getSupportFragmentManager().getFragments().size() == 0) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .add(R.id.fragment_container_main, ReviewFragment.newInstance())
                    .commit();
        }

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        if (preferences.contains(PreferencesHelper.PRO_VERSION_AVAILABILITY)) {
            if (!preferences.getBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, false)) {
                addAdvertisementBlock();
            }
        } else if (BillingProcessor.isIabServiceAvailable(this)) {
            billingProcessor = new BillingProcessor(this,
                    BuildConfig.GooglePlayLicenseKey,
                    new BillingProcessor.IBillingHandler() {
                        @Override
                        public void onProductPurchased(@NonNull String productId, @Nullable TransactionDetails details) {

                        }

                        @Override
                        public void onPurchaseHistoryRestored() {

                        }

                        @Override
                        public void onBillingError(int errorCode, @Nullable Throwable error) {
                            if (errorCode == Constants.BILLING_RESPONSE_RESULT_ITEM_ALREADY_OWNED) {
                                preferences.edit()
                                        .putBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, true)
                                        .apply();
                            } else if (errorCode != Constants.BILLING_RESPONSE_RESULT_SERVICE_UNAVAILABLE &&
                                    errorCode != Constants.BILLING_RESPONSE_RESULT_DEVELOPER_ERROR) {
                                Toast.makeText(getBaseContext(), "Purchase error " + errorCode, Toast.LENGTH_LONG).show();
                            }
                        }

                        @Override
                        public void onBillingInitialized() {
                            if (billingProcessor.loadOwnedPurchasesFromGoogle()) {
                                List<String> products = billingProcessor.listOwnedProducts();
                                if (products != null) {
                                    preferences.edit()
                                            .putBoolean(
                                                    PreferencesHelper.PRO_VERSION_AVAILABILITY,
                                                    products.contains(PreferencesHelper.PRO_VERSION)
                                            )
                                            .apply();
                                }
                                if (!preferences.getBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, false)) {
                                    addAdvertisementBlock();
                                }
                            } else {
                                addAdvertisementBlock();
                            }
                            billingProcessor.release();
                            billingProcessor = null;
                        }
                    });
        }
    }

    private AdView adView;

    private void addAdvertisementBlock() {
        MobileAds.initialize(this, BuildConfig.AdModAppId);

        adView = new AdView(this);
        adView.setAdSize(AdSize.BANNER);
        adView.setAdUnitId(BuildConfig.AdMobMainPageBlockId);

        LinearLayout layout = findViewById(R.id.container);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        layoutParams.gravity = Gravity.CENTER;
        layout.addView(adView, 0, layoutParams);

        AdRequest adRequest = new AdRequest.Builder().build();
        adView.loadAd(adRequest);
    }

    @Override
    protected void onDestroy() {
        stopService(new Intent(this, TransactionsWatcherService.class));
        stopService(new Intent(this, TransactionsSynchronizationService.class));
        if (adView != null) {
            adView.destroy();
        }
        if (billingProcessor != null) {
            billingProcessor.release();
        }
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        FragmentManager fragmentManager = getSupportFragmentManager();
        List<Fragment> fragments = fragmentManager.getFragments();
        if (fragments.size() > 0) {
            Class fragmentClass = fragments.get(0).getClass();
            if (fragmentClass == ReviewFragment.class) {
                outState.putInt(SELECTED_TAB_ID, R.id.main_navigation_review);
            } else if (fragmentClass == AccountListFragment.class) {
                outState.putInt(SELECTED_TAB_ID, R.id.main_navigation_accounts);
            } else if (fragmentClass == BudgetListFragment.class) {
                outState.putInt(SELECTED_TAB_ID, R.id.main_navigation_budgets);
            } else if (fragmentClass == ScheduledTransactionListFragment.class) {
                outState.putInt(SELECTED_TAB_ID, R.id.main_navigation_schedule);
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_top_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.main_top_menu_reports:
                Intent reportsIntent = new Intent(this, ReportsActivity.class);
                startActivity(reportsIntent);
                return true;
            case R.id.main_top_menu_currencies:
                Intent currenciesIntent = new Intent(this, CurrencyListActivity.class);
                startActivity(currenciesIntent);
                return true;
            case R.id.main_top_menu_settings:
                Intent settingsIntent = new Intent(this, SettingsActivity.class);
                startActivity(settingsIntent);
                return true;
            case R.id.main_top_menu_loan_calculator:
                Intent loanCalculatorIntent = LoanCalculatorActivity.newIntent(this);
                startActivity(loanCalculatorIntent);
                return true;

            default:
                return super.onOptionsItemSelected(item);
        }
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        switch (key) {
            case "app_theme":
                //Recreating app main activity when changing theme
                TaskStackBuilder.create(this)
                        .addNextIntent(new Intent(this, MainActivity.class))
                        .addNextIntent(this.getIntent())
                        .startActivities();
                break;
            case "app_language":
                Resources res = getResources();
                DisplayMetrics dm = res.getDisplayMetrics();
                Configuration conf = res.getConfiguration();
                String lang = sharedPreferences.getString(key, "Default");
                conf.locale = !lang.equals("Default") ? new Locale(lang) : Resources.getSystem().getConfiguration().locale;
                res.updateConfiguration(conf, dm);
                TaskStackBuilder.create(this)
                        .addNextIntent(new Intent(this, MainActivity.class))
                        .addNextIntent(this.getIntent())
                        .startActivities();
                break;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        PermissionsHelper.requestPermissions(this);

//        GoogleApiAvailability apiAvailability = GoogleApiAvailability.getInstance();
//        int errorCode = apiAvailability.isGooglePlayServicesAvailable(this);
//        if (errorCode != ConnectionResult.SUCCESS) {
//            Dialog errorDialog = apiAvailability
//                    .getErrorDialog(this, errorCode, REQUEST_ERROR,
//                            dialogInterface -> {
//                                finish();
//                            });
//            errorDialog.show();
//        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (billingProcessor == null || !billingProcessor.handleActivityResult(requestCode, resultCode, data)) {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

}
