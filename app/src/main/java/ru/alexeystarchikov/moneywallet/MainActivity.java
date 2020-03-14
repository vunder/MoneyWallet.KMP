package ru.alexeystarchikov.moneywallet;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.microsoft.appcenter.analytics.Analytics;
import com.microsoft.appcenter.crashes.Crashes;

import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.TaskStackBuilder;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.preference.PreferenceManager;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Preferences.SettingsActivity;
import ru.alexeystarchikov.moneywallet.Reports.ReportsActivity;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper;
import ru.alexeystarchikov.moneywallet.helpers.PermissionsHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper;

public class MainActivity extends AppCompatActivity
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    private static final String SELECTED_TAB_ID = "SELECTED_TAB_ID";

    @Inject
    MoneyWalletDatabase mDatabase;

    private boolean changeCurrentTab(int id) {
        switch (id) {
            case R.id.main_navigation_review:
                getSupportFragmentManager()
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                        .replace(R.id.fragment_container_main, ReviewFragment.newInstance())
                        .commit();
                return true;
            case R.id.main_navigation_accounts:
                getSupportFragmentManager()
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                        .replace(R.id.fragment_container_main, AccountListFragment.newInstance())
                        .commit();
                return true;
            case R.id.main_navigation_budgets:
                getSupportFragmentManager()
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                        .replace(R.id.fragment_container_main, BudgetListFragment.newInstance())
                        .commit();
                return true;
            case R.id.main_navigation_schedule:
                getSupportFragmentManager()
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                        .replace(R.id.fragment_container_main, ScheduledTransactionListFragment.newInstance())
                        .commit();
                return true;
        }
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ((App) getApplication()).getAppComponent().inject(this);

        PreferencesHelper.fillDefaultValues(getApplicationContext());
        AppThemeHelper.changeTheme(this);
        AppLanguageHelper.changeLanguage(this);

        if (PreferencesHelper.isReadyToRestore(this)) {
            mDatabase.recreate(this.getApplication());
            PreferencesHelper.restoreValues(this,
                    mDatabase.getOptionDao().getAll()
            );
            WidgetHelper.updateWidgets(this);
            PreferencesHelper.restoreDone(this);
        }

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
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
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
            case R.id.main_top_menu_catalogs:
                Intent catalogsIntent = new Intent(this, CatalogsActivity.class);
                startActivity(catalogsIntent);
                return true;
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
            case R.id.main_top_menu_about:
                Intent appAboutActivity = AppAboutActivity.newIntent(this);
                startActivity(appAboutActivity);
                return true;

            default:
                return super.onOptionsItemSelected(item);
        }
    }

    @SuppressLint("VisibleForTests")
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
                String lang = sharedPreferences.getString(key, "System");
                conf.locale = !StringUtils.isEmpty(lang) && !lang.equals("System")
                        ? new Locale(lang)
                        : Resources.getSystem().getConfiguration().locale;
                res.updateConfiguration(conf, dm);
                TaskStackBuilder.create(this)
                        .addNextIntent(new Intent(this, MainActivity.class))
                        .addNextIntent(this.getIntent())
                        .startActivities();
                break;
            case "crash_reports_enabled":
                Crashes.setEnabled(sharedPreferences.getBoolean(key, true));
                break;
            case "crash_reports_auto_send":
                boolean autoSend = sharedPreferences.getBoolean(key, false);
                if (autoSend) {
                    Crashes.notifyUserConfirmation(Crashes.ALWAYS_SEND);
                } else {
                    getSharedPreferences("AppCenter", MODE_PRIVATE).edit().remove(Crashes.PREF_KEY_ALWAYS_SEND).apply();
                }
                break;
            case "analytics_enabled":
                Analytics.setEnabled(sharedPreferences.getBoolean(key, true));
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
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            FragmentManager fm = getSupportFragmentManager();

            Fragment fragment = fm.findFragmentById(R.id.fragment_container_main);
            if (fragment instanceof OnBackPressed) {
                if (!((OnBackPressed) fragment).onBackPressed())
                    return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        //Passing activity result to fragment
        FragmentManager fm = getSupportFragmentManager();
        Fragment fragment = fm.findFragmentById(R.id.fragment_container_main);
        if (fragment != null) {
            fragment.onActivityResult(requestCode, resultCode, data);
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }
}
