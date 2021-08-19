package ru.alexeystarchikov.moneywallet.preferences

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.content.res.Resources
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import androidx.fragment.app.commit
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import androidx.work.*
import com.microsoft.appcenter.analytics.Analytics
import com.microsoft.appcenter.crashes.Crashes
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.SyncHandlerActivity
import ru.alexeystarchikov.moneywallet.cloud.CloudService
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.helpers.AnalyticsHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import java.util.*
import javax.inject.Inject
import kotlin.math.pow

class SettingsActivity : SingleFragmentActivity(),
    PreferenceFragmentCompat.OnPreferenceStartFragmentCallback, OnSharedPreferenceChangeListener {
    @Inject
    lateinit var cloudWrapper: CloudService

    @Inject
    lateinit var msalWrapper: MSALWrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as App).appComponent.inject(this)

        if (intent?.extras?.containsKey(SyncHandlerActivity.NOTIFICATION_ID) == true) {
            val notificationManager = NotificationManagerCompat.from(this)
            notificationManager.cancel(
                intent?.extras?.getInt(SyncHandlerActivity.NOTIFICATION_ID) ?: -1
            )
        }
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

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String) {
        when (key) {
            "app_theme" ->                 //Recreating app main activity when changing theme
                TaskStackBuilder.create(this)
                    .addNextIntent(Intent(this, MainActivity::class.java))
                    .addNextIntent(this.intent)
                    .startActivities()
            "app_language" -> {
                val res = resources
                val dm = res.displayMetrics
                val conf = res.configuration
                val lang = sharedPreferences.getString(key, "System")
                conf.locale =
                    if (!lang.isNullOrBlank() && lang != "System") Locale(lang) else Resources.getSystem().configuration.locale
                res.updateConfiguration(conf, dm)
                TaskStackBuilder.create(this)
                    .addNextIntent(Intent(this, MainActivity::class.java))
                    .addNextIntent(this.intent)
                    .startActivities()
            }
            "crash_reports_auto_send" -> {
                val autoSend = sharedPreferences.getBoolean(key, false)
                if (autoSend) {
                    Crashes.notifyUserConfirmation(Crashes.ALWAYS_SEND)
                } else {
                    getSharedPreferences("AppCenter", Context.MODE_PRIVATE).edit()
                        .remove(Crashes.PREF_KEY_ALWAYS_SEND).apply()
                }
            }
            "analytics_enabled", "crash_reports_enabled" -> {
                val analyticsEnabled = sharedPreferences.getBoolean(key, true)
                val crashReportsEnabled = sharedPreferences.getBoolean(key, true)
                Analytics.setEnabled(analyticsEnabled)
                Crashes.setEnabled(crashReportsEnabled)
                AnalyticsHelper.configureAnalytics(this, analyticsEnabled, crashReportsEnabled)
            }
            PreferencesHelper.DATABASE_AUTO_BACKUP, PreferencesHelper.DATABASE_AUTO_BACKUP_PERIOD -> {
                configureAutoBackup(sharedPreferences)
            }
            PreferencesHelper.AUTO_SYNC, PreferencesHelper.AUTO_SYNC_PERIOD, PreferencesHelper.AUTO_SYNC_WIFI_ONLY -> {
                configureAutoSync(sharedPreferences)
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
                if (cloudWrapper.init()) {
                    val quota = cloudWrapper.getQuota()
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
                    BackupWorker.launchPeriodically(this@SettingsActivity, getDays(period))
                } else {
                    sharedPreferences.edit()
                        .putBoolean(PreferencesHelper.DATABASE_AUTO_BACKUP, false).apply()
                }
            }
        } else {
            BackupWorker.cancelPeriodically(this)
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

    private fun getDays(value: String?): Int {
        when (value) {
            "1day" -> return 1
            "3days" -> return 3
            "7days" -> return 7
        }
        return 1
    }
}
