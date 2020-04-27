package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Services.BackupWorker;
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class SettingsActivity extends SingleFragmentActivity
        implements PreferenceFragmentCompat.OnPreferenceStartFragmentCallback,
        SharedPreferences.OnSharedPreferenceChangeListener {

    @Inject
    OneDriveClientWrapper oneDriveWrapper;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ((App) getApplication()).getAppComponent().inject(this);

        PreferenceManager.getDefaultSharedPreferences(this).registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    protected Fragment createFragment() {
        return new SettingsFragment();
    }

//    @Override
//    protected void onResume() {
//        super.onResume();
//        setTitle(R.string.prefs_activity_title);
//    }
//
    @Override
    public boolean onPreferenceStartFragment(PreferenceFragmentCompat caller, androidx.preference.Preference pref) {
        // Instantiate the new Fragment
        final Bundle args = pref.getExtras();
        final Fragment fragment = getSupportFragmentManager().getFragmentFactory().instantiate(
                getClassLoader(),
                pref.getFragment());
        fragment.setArguments(args);
        fragment.setTargetFragment(caller, 0);
        // Replace the existing Fragment with the new Fragment
        getSupportFragmentManager().beginTransaction()
                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
        if (fragment instanceof SecurityPreferenceFragment) {
            setTitle(R.string.prefs_security);
        } else if (fragment instanceof ApplicationPreferenceFragment) {
            setTitle(R.string.prefs_application);
        } else if (fragment instanceof TransactionsPreferenceFragment) {
            setTitle(R.string.prefs_transactions);
        } else if (fragment instanceof ConfirmationsPreferenceFragment) {
            setTitle(R.string.prefs_confirmations);
        } else if (fragment instanceof DatabasePreferenceFragment) {
            setTitle(R.string.prefs_database);
        } else if (fragment instanceof SynchronizationPreferenceFragment) {
            setTitle(R.string.prefs_synchronization);
        } else if (fragment instanceof AnalyticsPreferenceFragment) {
            setTitle(R.string.prefs_app_analytics);
        } else {
            setTitle(R.string.prefs_activity_title);
        }
        return true;
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (key.equals(PreferencesHelper.DATABASE_AUTO_BACKUP) || key.equals(PreferencesHelper.DATABASE_AUTO_BACKUP_PERIOD)) {
            configureAutoBackup(
                    sharedPreferences.getBoolean(PreferencesHelper.DATABASE_AUTO_BACKUP, false),
                    sharedPreferences.getString(PreferencesHelper.DATABASE_AUTO_BACKUP_PERIOD, "3days")
            );
        }
    }

    @Override
    protected void onDestroy() {
        PreferenceManager.getDefaultSharedPreferences(this).unregisterOnSharedPreferenceChangeListener(this);
        super.onDestroy();
    }

    private void configureAutoBackup(boolean enabled, String period) {
        if (enabled) {
            oneDriveWrapper.init().filter(x -> x).doOnSuccess(x -> {
                Constraints constraints = new Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build();
                PeriodicWorkRequest backupWorkRequest = new PeriodicWorkRequest.Builder(BackupWorker.class, getDays(period), TimeUnit.DAYS)
                        .setConstraints(constraints)
                        .setInitialDelay(PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS, TimeUnit.MILLISECONDS)
                        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS, TimeUnit.MILLISECONDS)
                        .addTag("autoBackup")
                        .build();
                WorkManager.getInstance(this).enqueueUniquePeriodicWork("autoBackup", ExistingPeriodicWorkPolicy.REPLACE, backupWorkRequest);
            }).subscribe();
        } else {
            WorkManager.getInstance(this).cancelAllWorkByTag("autoBackup");
            WorkManager.getInstance(this).cancelUniqueWork("autoBackup");
        }
    }

    private int getDays(String value) {
        switch (value) {
            case "1day":
                return 1;
            case "3days":
                return 3;
            case "7days":
                return 7;
        }
        return 1;
    }
}
