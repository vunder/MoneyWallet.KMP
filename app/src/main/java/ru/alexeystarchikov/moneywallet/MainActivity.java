package ru.alexeystarchikov.moneywallet;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.Handler;
import android.preference.PreferenceManager;
import android.support.design.widget.BottomNavigationView;
import android.support.v4.app.Fragment;
import android.support.v4.app.FragmentManager;
import android.support.v4.app.FragmentTransaction;
import android.support.v4.app.TaskStackBuilder;
import android.support.v7.app.AppCompatActivity;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Preferences.SettingsActivity;
import ru.alexeystarchikov.moneywallet.Services.SynchronizationService;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper;
import ru.alexeystarchikov.moneywallet.helpers.PermissionsHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class MainActivity extends AppCompatActivity implements SharedPreferences.OnSharedPreferenceChangeListener {

    private static final String TAG = MainActivity.class.getSimpleName();
    private static final String SELECTED_TAB_ID = "SELECTED_TAB_ID";
    private static final int REQUEST_ERROR = 0;

    private boolean changeCurrentTab(int id) {
        switch (id) {
            case R.id.main_navigation_review:
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container_main, ReviewFragment.newInstance())
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                        .commit();
                return true;
            case R.id.main_navigation_accounts:
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container_main, AccountListFragment.newInstance())
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                        .commit();
                return true;
            case R.id.main_navigation_budgets:
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container_main, BudgetListFragment.newInstance())
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                        .commit();
                return true;
            case R.id.main_navigation_schedule:
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container_main, ScheduledTransactionListFragment.newInstance())
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                        .commit();
                return true;
        }
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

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
            case R.id.main_top_menu_currencies:
                Intent currenciesIntent = new Intent(this, CurrencyListActivity.class);
                startActivity(currenciesIntent);
                return true;
            case R.id.main_top_menu_settings:
                Intent settingsIntent = new Intent(this, SettingsActivity.class);
                startActivity(settingsIntent);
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
            case "sync_enabled":
                if (sharedPreferences.getBoolean(key, false)) {
                    querySynchronization();
                }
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

        new Handler().postDelayed(this::querySynchronization, 3000);
    }

    private void querySynchronization() {
        if (PreferenceManager.getDefaultSharedPreferences(this).getBoolean("sync_enabled", false)) {
            Log.d(TAG, "querySynchronization");
            Handler handler = new Handler();
            handler.postDelayed(this::processSynchronization, 30 * 1000);
        }
    }

    private void processSynchronization() {
        Log.d(TAG, "processSynchronization");
        OneDriveClientWrapper wrapper = OneDriveClientWrapper.getInstance(this);
        if (!wrapper.isNetworkEnabled() || !wrapper.isSyncEnabled()) {
            querySynchronization();
            return;
        }
        wrapper.init().subscribe(
                initialized -> {
                    SynchronizationService service = SynchronizationService.getInstance(this);
                    Observable<byte[]> dataObservable = null;
                    for (String subscriber : service.getSubsribers()) {
                        Observable<byte[]> observable = wrapper.getTransactions(subscriber);
                        if (dataObservable == null) {
                            dataObservable = observable;
                        } else {
                            dataObservable = dataObservable.mergeWith(observable);
                        }
                    }
                    File folder = new File(this.getFilesDir().getPath() + "/SyncReceive");
                    if (!folder.exists()) {
                        folder.mkdir();
                    }
                    if (dataObservable != null) {
                        dataObservable.observeOn(AndroidSchedulers.mainThread()).subscribe(
                                bytes -> {
                                    StringBuilder filename = new StringBuilder(Long.toString(Calendar.getInstance(Locale.getDefault()).getTime().getTime()));
                                    File file;
                                    do {
                                        file = new File(folder, filename + ".xml");
                                        if (file.exists()) {
                                            filename.append("1");
                                        }
                                    } while (file.exists());
                                    FileOutputStream outputStream = new FileOutputStream(file);
                                    outputStream.write(bytes);
                                    outputStream.close();
                                },
                                exception -> {
                                },
                                this::querySynchronization
                        );
                    } else {
                        querySynchronization();
                    }
                }
        );
    }

}
