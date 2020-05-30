package ru.alexeystarchikov.moneywallet;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.UpdateAvailability;
import com.google.android.play.core.tasks.Task;
import com.microsoft.appcenter.analytics.Analytics;
import com.microsoft.appcenter.crashes.Crashes;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.TaskStackBuilder;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.preference.PreferenceManager;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;
import androidx.work.BackoffPolicy;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import hotchemi.android.rate.AppRate;
import ru.alexeystarchikov.moneywallet.Accounts.AccountListFragment;
import ru.alexeystarchikov.moneywallet.Budgets.BudgetListFragment;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Preferences.SettingsActivity;
import ru.alexeystarchikov.moneywallet.Reports.ReportsActivity;
import ru.alexeystarchikov.moneywallet.Services.DatabaseMaintenanceWorker;
import ru.alexeystarchikov.moneywallet.Services.Notifications.SyncReceivingNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.SyncSendingNotification;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper;
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.PermissionsHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper;

public class MainActivity extends AppCompatActivity
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    public static final String SELECTED_TAB_ID = "SELECTED_TAB_ID";

    @Inject
    MoneyWalletDatabase mDatabase;

    private ViewPager2 viewPager;
    private MenuItem prevMenuItem;

    private boolean changeCurrentTab(int id) {
        switch (id) {
            case R.id.main_navigation_review:
                viewPager.setCurrentItem(0);
                return true;
            case R.id.main_navigation_accounts:
                viewPager.setCurrentItem(1);
                return true;
            case R.id.main_navigation_schedule:
                viewPager.setCurrentItem(2);
                return true;
            case R.id.main_navigation_budgets:
                viewPager.setCurrentItem(3);
                return true;
        }
        return false;
    }

//    private BroadcastReceiver mPowerKeyReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

//        final IntentFilter theFilter = new IntentFilter();
//        /** System Defined Broadcast */
//        theFilter.addAction(Intent.ACTION_USER_PRESENT);
//
//        mPowerKeyReceiver = new BroadcastReceiver() {
//            @Override
//            public void onReceive(Context context, Intent intent) {
//                //
//            }
//        };
//        getApplicationContext().registerReceiver(mPowerKeyReceiver, theFilter);

        ((App) getApplication()).getAppComponent().inject(this);

        PreferencesHelper.fillDefaultValues(getApplicationContext());
        AppThemeHelper.changeTheme(this);
        AppLanguageHelper.changeLanguage(this);

        if (PreferencesHelper.isReadyToRestore(this)) {
            mDatabase.recreate(this.getApplication());
            PreferencesHelper.restoreValues(this,
                    mDatabase.getOptionDao().getAll()
            );
            WidgetHelper.updateAccountsBalanceWidgets(this);
            PreferencesHelper.restoreDone(this);
        }

        setContentView(R.layout.activity_main);

        PreferenceManager.getDefaultSharedPreferences(getApplicationContext())
                .registerOnSharedPreferenceChangeListener(this);

        BottomNavigationView navigation = findViewById(R.id.main_navigation);
        navigation.setOnNavigationItemSelectedListener(menuItem -> changeCurrentTab(menuItem.getItemId()));
        viewPager = findViewById(R.id.fragment_container_main);
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                if (prevMenuItem != null)
                    prevMenuItem.setChecked(false);
                else
                    navigation.getMenu().getItem(0).setChecked(false);

                navigation.getMenu().getItem(position).setChecked(true);
                prevMenuItem = navigation.getMenu().getItem(position);
            }
        });

        setupViewPager();

        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(SELECTED_TAB_ID)) {
                changeCurrentTab(savedInstanceState.getInt(SELECTED_TAB_ID));
            }
        } else if (getIntent() != null && getIntent().getExtras() != null && getIntent().getExtras().containsKey(SELECTED_TAB_ID)) {
            viewPager.setCurrentItem(getIntent().getExtras().getInt(SELECTED_TAB_ID, 0));
        }

        createDatabaseCheckWorker(this);
        createRateAppReminder(this);
        checkForUpdate(this);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putInt(SELECTED_TAB_ID, viewPager.getCurrentItem());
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

        if (!EventBus.getDefault().isRegistered(this))
            EventBus.getDefault().register(this);
        syncTitle = getString(R.string.prefs_sync_message_title);
        syncSendingAndReceiving = getString(R.string.prefs_sync_sending_and_receiving_data);
        syncSending = getString(R.string.prefs_sync_sending_data);
        syncReceiving = getString(R.string.prefs_sync_receiving_data);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            FragmentManager fragmentManager = getSupportFragmentManager();

            // https://stackoverflow.com/a/59281069/3859542
            String fragmentName = "f" + viewPager.getCurrentItem();
            Fragment fragment = getSupportFragmentManager().findFragmentByTag(fragmentName);
            if (fragment instanceof OnBackPressed) {
                if (!((OnBackPressed) fragment).onBackPressed())
                    return true;
            }

            for (Fragment fmFragment : fragmentManager.getFragments()) {
                if (fmFragment.isInLayout()) {
                    if (fmFragment instanceof OnBackPressed) {
                        if (!((OnBackPressed) fmFragment).onBackPressed())
                            return true;
                    }
                }
            }

            fragment = fragmentManager.findFragmentById(R.id.fragment_container_main);
            if (fragment instanceof OnBackPressed) {
                if (!((OnBackPressed) fragment).onBackPressed())
                    return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onDestroy() {
        EventBus.getDefault().unregister(this);
//        getApplicationContext().unregisterReceiver(mPowerKeyReceiver);
        super.onDestroy();
    }

    private long lastPress;
    private Toast backpressToast;

    @Override
    public void onBackPressed() {
        boolean appExitConfirmation = PreferenceManager.getDefaultSharedPreferences(this).getBoolean(PreferencesHelper.APP_EXIT_CONFIRMATION, true);
        if (appExitConfirmation) {
            long currentTime = System.currentTimeMillis();
            if (currentTime - lastPress > 5000) {
                backpressToast = Toast.makeText(getBaseContext(), R.string.prefs_confirmations_app_exit_toast, Toast.LENGTH_LONG);
                backpressToast.show();
                lastPress = currentTime;
            } else {
                if (backpressToast != null)
                    backpressToast.cancel();
                super.onBackPressed();
            }
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        //Passing activity result to fragment
        FragmentManager fm = getSupportFragmentManager();
        List<Fragment> fragments = fm.getFragments();
        if (!fragments.isEmpty()) {
            Fragment fragment = fragments.get(fragments.size() - 1);
            if (fragment != null) {
                fragment.onActivityResult(requestCode, resultCode, data);
            } else {
                super.onActivityResult(requestCode, resultCode, data);
            }
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    private boolean sending;
    private boolean receiving;
    private String syncTitle;
    private String syncSendingAndReceiving;
    private String syncReceiving;
    private String syncSending;

    @Subscribe
    public void onSyncSendingNotification(SyncSendingNotification syncNotification) {
        if (syncNotification.active != sending) {
            sending = syncNotification.active;
            refreshSyncNotification();
        }
    }

    @Subscribe
    public void onSyncReceivingNotification(SyncReceivingNotification syncNotification) {
        if (syncNotification.active != receiving) {
            receiving = syncNotification.active;
            refreshSyncNotification();
        }
    }

    private void refreshSyncNotification() {
        String message = "";
        if (receiving && sending) {
            message = syncSendingAndReceiving;
        } else if (receiving) {
            message += syncReceiving;
        } else if (sending) {
            message += syncSending;
        }
        if (!StringUtils.isEmpty(message)) {
            Handler mainHandler = new Handler(getMainLooper());
            String finalMessage = message;
            mainHandler.post(() ->
                    Toast.makeText(getBaseContext(), syncTitle + " " + finalMessage, Toast.LENGTH_SHORT).show()
            );
        }
    }

    private void setupViewPager() {
        viewPager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                switch (position) {
                    case 0:
                        return ReviewFragment.newInstance();
                    case 1:
                        return AccountListFragment.newInstance();
                    case 2:
                        return ScheduledTransactionListFragment.newInstance();
                    case 3:
                        return BudgetListFragment.newInstance();
                }
                return ReviewFragment.newInstance();
            }

            @Override
            public int getItemCount() {
                return 4;
            }
        });
    }

    private void createDatabaseCheckWorker(Context context) {
        ExistingPeriodicWorkPolicy policy = ExistingPeriodicWorkPolicy.KEEP;
        try {
            List<WorkInfo> info = WorkManager.getInstance(context).getWorkInfosForUniqueWork(DatabaseMaintenanceWorker.JOB_UNIQUE_NAME).get();
            if (info.isEmpty() || info.get(0).getState().isFinished()) {
                policy = ExistingPeriodicWorkPolicy.REPLACE;
            } else if (info.get(0).getState() == WorkInfo.State.ENQUEUED) {
                return;
            }
        } catch (ExecutionException | InterruptedException ignored) {
            policy = ExistingPeriodicWorkPolicy.REPLACE;
        }

        Calendar now = Calendar.getInstance(Locale.getDefault());
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        DateTimeHelper.resetTime(calendar);
        calendar.set(Calendar.HOUR_OF_DAY, 12);
        if (now.after(calendar))
            calendar.add(Calendar.DATE, 1);

        PeriodicWorkRequest scheduleRequest = new PeriodicWorkRequest.Builder(DatabaseMaintenanceWorker.class, 7, TimeUnit.DAYS)
                .setInitialDelay(calendar.getTimeInMillis() - now.getTimeInMillis(), TimeUnit.MILLISECONDS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS, TimeUnit.MILLISECONDS)
                .build();

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(DatabaseMaintenanceWorker.JOB_UNIQUE_NAME, policy, scheduleRequest);
    }

    private void createRateAppReminder(Activity activity) {
        AppRate.with(activity)
                .setInstallDays(3) // default 10, 0 means install day.
                .setLaunchTimes(10) // default 10
                .setRemindInterval(2) // default 1
                .setShowLaterButton(true) // default true
                .setDebug(false) // default false
                .monitor();

        // Show a dialog if meets conditions
        AppRate.showRateDialogIfMeetsConditions(activity);
    }

    private void checkForUpdate(Activity activity) {
        AppUpdateManager appUpdateManager = AppUpdateManagerFactory.create(activity);

        Task<AppUpdateInfo> appUpdateInfoTask = appUpdateManager.getAppUpdateInfo();

        appUpdateInfoTask.addOnSuccessListener(appUpdateInfo -> {
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                    && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                if (!activity.isFinishing()) {
                    try {
                        startUpdate(appUpdateInfo, activity, appUpdateManager);
                    } catch (IntentSender.SendIntentException e) {
                        CrashesHelper.logError(e, "checkForUpdate.addOnSuccessListener");
                    }
                }
            }
        });
    }

    private void startUpdate(AppUpdateInfo appUpdateInfo, Activity activity, AppUpdateManager appUpdateManager)
            throws IntentSender.SendIntentException {
        appUpdateManager.startUpdateFlowForResult(
                appUpdateInfo,
                AppUpdateType.IMMEDIATE,
                activity,
                1);
    }
}
