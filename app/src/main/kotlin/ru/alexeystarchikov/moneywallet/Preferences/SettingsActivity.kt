package ru.alexeystarchikov.moneywallet.Preferences

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.os.Bundle
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import androidx.work.*
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Services.BackupWorker
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class SettingsActivity : SingleFragmentActivity(), PreferenceFragmentCompat.OnPreferenceStartFragmentCallback, OnSharedPreferenceChangeListener {
    @Inject
    lateinit var oneDriveWrapper: OneDriveClientWrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as App).appComponent.inject(this)
    }

    override fun createFragment(): Fragment {
        return SettingsFragment()
    }

    override fun onPreferenceStartFragment(caller: PreferenceFragmentCompat, pref: Preference): Boolean {
        // Instantiate the new Fragment
        val args = pref.extras
        val fragment = supportFragmentManager.fragmentFactory.instantiate(
                classLoader,
                pref.fragment)
        fragment.arguments = args
        @Suppress("DEPRECATION")
        fragment.setTargetFragment(caller, 0)
        // Replace the existing Fragment with the new Fragment
        supportFragmentManager.beginTransaction()
                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit()
        when (fragment) {
            is SecurityPreferenceFragment ->
                setTitle(R.string.prefs_security)
            is ApplicationPreferenceFragment ->
                setTitle(R.string.prefs_application)
            is TransactionsPreferenceFragment ->
                setTitle(R.string.prefs_transactions)
            is ConfirmationsPreferenceFragment ->
                setTitle(R.string.prefs_confirmations)
            is DatabasePreferenceFragment ->
                setTitle(R.string.prefs_database)
            is SharedDataPreferenceFragment ->
                setTitle(R.string.prefs_shared_data)
            is AnalyticsPreferenceFragment ->
                setTitle(R.string.prefs_app_analytics)
            else ->
                setTitle(R.string.prefs_activity_title)
        }
        return true
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String) {
        if (key == PreferencesHelper.DATABASE_AUTO_BACKUP || key == PreferencesHelper.DATABASE_AUTO_BACKUP_PERIOD) {
            configureAutoBackup(
                    sharedPreferences.getBoolean(PreferencesHelper.DATABASE_AUTO_BACKUP, false),
                    sharedPreferences.getString(PreferencesHelper.DATABASE_AUTO_BACKUP_PERIOD, "3days")
            )
        }
    }

    override fun onStart() {
        super.onStart()
        PreferenceManager.getDefaultSharedPreferences(this).registerOnSharedPreferenceChangeListener(this)
    }

    override fun onStop() {
        super.onStop()
        PreferenceManager.getDefaultSharedPreferences(this).unregisterOnSharedPreferenceChangeListener(this)
    }

    private fun configureAutoBackup(enabled: Boolean, period: String?) {
        if (enabled) {
            oneDriveWrapper.init().filter { x: Boolean? -> x!! }.doOnSuccess {
                val constraints = Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                val backupWorkRequest: PeriodicWorkRequest = PeriodicWorkRequest.Builder(BackupWorker::class.java, getDays(period), TimeUnit.DAYS)
                        .setConstraints(constraints)
                        .setInitialDelay(PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS, TimeUnit.MILLISECONDS)
                        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS, TimeUnit.MILLISECONDS)
                        .build()
                WorkManager.getInstance(this).enqueueUniquePeriodicWork(BackupWorker.JOB_UNIQUE_NAME, ExistingPeriodicWorkPolicy.REPLACE, backupWorkRequest)
            }.subscribe()
        } else {
            WorkManager.getInstance(this).cancelUniqueWork(BackupWorker.JOB_UNIQUE_NAME)
        }
    }

    private fun getDays(value: String?): Long {
        when (value) {
            "1day" -> return 1
            "3days" -> return 3
            "7days" -> return 7
        }
        return 1
    }
}