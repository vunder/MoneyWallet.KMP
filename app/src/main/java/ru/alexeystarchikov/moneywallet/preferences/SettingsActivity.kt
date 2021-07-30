package ru.alexeystarchikov.moneywallet.preferences

import android.content.Intent
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import androidx.fragment.app.commit
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import androidx.work.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.cloud.OneDriveService
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlin.math.pow

class SettingsActivity : SingleFragmentActivity(),
    PreferenceFragmentCompat.OnPreferenceStartFragmentCallback, OnSharedPreferenceChangeListener {
    @Inject
    lateinit var oneDriveWrapper: OneDriveService

    @Inject
    lateinit var msalWrapper: MSALWrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as App).appComponent.inject(this)
    }

    override fun createFragment(): Fragment {
        return SettingsFragment()
    }

    override fun onPreferenceStartFragment(
        caller: PreferenceFragmentCompat,
        pref: Preference
    ): Boolean {
        // Instantiate the new Fragment
        val args = pref.extras
        val fragment = supportFragmentManager.fragmentFactory.instantiate(
            classLoader,
            pref.fragment
        )
        fragment.arguments = args
        fragment.setTargetFragment(caller, 0)
        // Replace the existing Fragment with the new Fragment
        supportFragmentManager.commit {
            setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
            replace(R.id.fragment_container, fragment)
            addToBackStack(null)
        }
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
            is SynchronizationPreferenceFragment ->
                setTitle(R.string.prefs_sync)
            is AnalyticsPreferenceFragment ->
                setTitle(R.string.prefs_app_analytics)
            else ->
                setTitle(R.string.prefs_activity_title)
        }
        return true
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        when (key) {
            PreferencesHelper.DATABASE_AUTO_BACKUP, PreferencesHelper.DATABASE_AUTO_BACKUP_PERIOD -> {
                configureAutoBackup(sharedPreferences!!)
            }
            PreferencesHelper.AUTO_SYNC, PreferencesHelper.AUTO_SYNC_PERIOD, PreferencesHelper.AUTO_SYNC_WIFI_ONLY -> {
                configureAutoSync(sharedPreferences!!)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        PreferenceManager.getDefaultSharedPreferences(this)
            .registerOnSharedPreferenceChangeListener(this)
    }

    override fun onStop() {
        super.onStop()
        PreferenceManager.getDefaultSharedPreferences(this)
            .unregisterOnSharedPreferenceChangeListener(this)
    }

    private fun configureAutoBackup(sharedPreferences: SharedPreferences) {
        val enabled = sharedPreferences.getBoolean(PreferencesHelper.DATABASE_AUTO_BACKUP, false)
        val period =
            sharedPreferences.getString(PreferencesHelper.DATABASE_AUTO_BACKUP_PERIOD, "3days")
        if (enabled) {
            lifecycleScope.launch {
                oneDriveWrapper.init()
                    .collect {
                        if (it) {
                            oneDriveWrapper.getQuota().collect { quota ->
                                if (quota.remaining <= 10_000_000) {
                                    //show insufficient space message
                                    AlertDialog.Builder(this@SettingsActivity)
                                        .setTitle(R.string.onedrive_insufficient_space_title)
                                        .setMessage(
                                            getString(
                                                R.string.onedrive_insufficient_space_message,
                                                quota.remaining / 1024.0 / 1024.0
                                            )
                                        )
                                        .setPositiveButton(R.string.onedrive_insufficient_space_button) { _, _ ->
                                            startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse("https://onedrive.live.com/?v=managestorage")
                                                )
                                            )
                                        }
                                        .show()
                                }
                            }
                            val constraints = Constraints.Builder()
                                .setRequiredNetworkType(NetworkType.CONNECTED)
                                .build()
                            val backupWorkRequest: PeriodicWorkRequest =
                                PeriodicWorkRequest.Builder(
                                    BackupWorker::class.java,
                                    getDays(period),
                                    TimeUnit.DAYS
                                )
                                    .setConstraints(constraints)
                                    .setInitialDelay(
                                        PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS,
                                        TimeUnit.MILLISECONDS
                                    )
                                    .setBackoffCriteria(
                                        BackoffPolicy.EXPONENTIAL,
                                        PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS,
                                        TimeUnit.MILLISECONDS
                                    )
                                    .build()
                            WorkManager.getInstance(this@SettingsActivity)
                                .enqueueUniquePeriodicWork(
                                    BackupWorker.JOB_UNIQUE_NAME,
                                    ExistingPeriodicWorkPolicy.REPLACE,
                                    backupWorkRequest
                                )
                        } else {
                            sharedPreferences.edit()
                                .putBoolean(PreferencesHelper.DATABASE_AUTO_BACKUP, false).apply()
                        }
                    }
            }
//            oneDriveWrapper.init().doOnSuccess {
//                if (it) {
//                    oneDriveWrapper.getQuota().subscribe(
//                        {
//                            if (it.remaining <= 10_000_000) {
//                                //show insufficient space message
//                                AlertDialog.Builder(this)
//                                    .setTitle(R.string.onedrive_insufficient_space_title)
//                                    .setMessage(
//                                        getString(
//                                            R.string.onedrive_insufficient_space_message,
//                                            it.remaining / 1024.0 / 1024.0
//                                        )
//                                    )
//                                    .setPositiveButton(R.string.onedrive_insufficient_space_button) { _, _ ->
//                                        startActivity(
//                                            Intent(
//                                                Intent.ACTION_VIEW,
//                                                Uri.parse("https://onedrive.live.com/?v=managestorage")
//                                            )
//                                        )
//                                    }
//                                    .show()
//                            }
//                        },
//                        {}
//                    )
//                    val constraints = Constraints.Builder()
//                        .setRequiredNetworkType(NetworkType.CONNECTED)
//                        .build()
//                    val backupWorkRequest: PeriodicWorkRequest = PeriodicWorkRequest.Builder(
//                        BackupWorker::class.java,
//                        getDays(period),
//                        TimeUnit.DAYS
//                    )
//                        .setConstraints(constraints)
//                        .setInitialDelay(
//                            PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS,
//                            TimeUnit.MILLISECONDS
//                        )
//                        .setBackoffCriteria(
//                            BackoffPolicy.EXPONENTIAL,
//                            PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS,
//                            TimeUnit.MILLISECONDS
//                        )
//                        .build()
//                    WorkManager.getInstance(this).enqueueUniquePeriodicWork(
//                        BackupWorker.JOB_UNIQUE_NAME,
//                        ExistingPeriodicWorkPolicy.REPLACE,
//                        backupWorkRequest
//                    )
//                } else {
//                    sharedPreferences.edit()
//                        .putBoolean(PreferencesHelper.DATABASE_AUTO_BACKUP, false).apply()
//                }
//            }.subscribe()
        } else {
            WorkManager.getInstance(this).cancelUniqueWork(BackupWorker.JOB_UNIQUE_NAME)
        }
    }

    private fun configureAutoSync(sharedPreferences: SharedPreferences) {
        val enabled = sharedPreferences.getBoolean(PreferencesHelper.SYNC_ENABLED, false)
        val autoSync = sharedPreferences.getBoolean(PreferencesHelper.AUTO_SYNC, false)
        if (enabled && autoSync) {
            lifecycleScope.launchWhenStarted {
                msalWrapper.state
                    .filter { it == AuthState.SignedIn }
                    .filter { sharedPreferences.getBoolean(PreferencesHelper.AUTO_SYNC, false) }
                    .collect {
                        val period =
                            sharedPreferences.getString(PreferencesHelper.AUTO_SYNC_PERIOD, "0")
                                ?.toInt() ?: 0
                        SynchronizationWorker.launchPeriodically(
                            this@SettingsActivity,
                            2.0.pow(period).toInt(),
                            sharedPreferences.getBoolean(
                                PreferencesHelper.AUTO_SYNC_WIFI_ONLY,
                                false
                            ),
                            msalWrapper.userId,
                            msalWrapper.authHeader
                        )
                    }
            }
        } else {
            SynchronizationWorker.cancelPeriodically(this)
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
