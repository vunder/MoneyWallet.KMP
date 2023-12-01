package ru.alexeystarchikov.moneywallet.preferences

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.os.Build
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.compose.runtime.Composable
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.work.*
import com.microsoft.appcenter.crashes.Crashes
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.*
import ru.alexeystarchikov.moneywallet.application.AppTracer
import ru.alexeystarchikov.moneywallet.cloud.CloudService
import ru.alexeystarchikov.moneywallet.cloud.checkQuotaAndShowDialog
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.preferences.application.PreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.PreferencesScreen
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import java.util.*
import javax.inject.Inject
import kotlin.math.pow

@AndroidEntryPoint
class SettingsActivity :
    ComposableActivityBase(),
// SingleFragmentActivity(),
//    PreferenceFragmentCompat.OnPreferenceStartFragmentCallback,
    OnSharedPreferenceChangeListener {
    @Inject
    lateinit var cloudWrapper: CloudService

    @Inject
    lateinit var tracer: AppTracer

    private var _viewModel: PreferencesViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (intent?.extras?.containsKey(SignInHandlerActivity.NOTIFICATION_ID) == true) {
            val notificationManager = NotificationManagerCompat.from(this)
            notificationManager.cancel(
                intent?.extras?.getInt(SignInHandlerActivity.NOTIFICATION_ID) ?: -1
            )
        }
        tracer.event("PreferenceNavigation", mapOf("screen" to "default"))

        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (_viewModel?.screenValue != null) {
                _viewModel?.setActiveScreen(null)
            } else {
                this.remove()
                onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)

//        (supportFragmentManager.findFragmentById(R.id.fragment_container) as? SettingsFragment)
//            ?.onNewIntent(intent)
    }

    @Composable
    override fun ScreenContent() {
        _viewModel = hiltViewModel()
        PreferencesScreen(
//            viewModel = _viewModel!!,
            onNavigateBack = { onBackPressedDispatcher.onBackPressed() })
    }

//    override fun createFragment(): Fragment {
//        return SettingsFragment()
//    }

//    override fun onPreferenceStartFragment(
//        caller: PreferenceFragmentCompat,
//        pref: Preference
//    ): Boolean {
//        // Instantiate the new Fragment
//        val args = pref.extras
//        val fragment = supportFragmentManager.fragmentFactory.instantiate(
//            classLoader,
//            pref.fragment ?: ""
//        )
//        fragment.arguments = args
//        fragment.setTargetFragment(caller, 0)
//        // Replace the existing Fragment with the new Fragment
//        supportFragmentManager.commit {
//            setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
//            replace(R.id.fragment_container, fragment)
//            addToBackStack(null)
//        }
//        title = pref.title
//        return true
//    }

    @SuppressLint("VisibleForTests")
    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
        when (key) {
            "app_theme" ->                 //Recreating app main activity when changing theme
                TaskStackBuilder.create(this)
                    .addNextIntent(Intent(this, MainActivity::class.java))
                    .addNextIntent(this.intent)
                    .startActivities()

            "app_language" -> {
                // Just restarting activity when changing language
                TaskStackBuilder.create(this)
                    .addNextIntent(Intent(this, MainActivity::class.java))
                    .addNextIntent(this.intent)
                    .startActivities()
            }

//            "crash_reports_auto_send" -> {
//                val autoSend = sharedPreferences.getBoolean(key, false)
//                if (autoSend) {
//                    Crashes.notifyUserConfirmation(Crashes.ALWAYS_SEND)
//                } else {
//                    getSharedPreferences("AppCenter", Context.MODE_PRIVATE).edit()
//                        .remove(Crashes.PREF_KEY_ALWAYS_SEND).apply()
//                }
//            }

//            "analytics_enabled", "crash_reports_enabled" -> {
//                PreferencesHelper.configureAnalytics(this)
//            }

            PreferencesHelper.DATABASE_AUTO_BACKUP, PreferencesHelper.DATABASE_AUTO_BACKUP_PERIOD -> {
                configureAutoBackup(sharedPreferences)
            }

            PreferencesHelper.AUTO_SYNC, PreferencesHelper.AUTO_SYNC_PERIOD, PreferencesHelper.AUTO_SYNC_WIFI_ONLY -> {
                configureAutoSync(sharedPreferences)
            }

            "qrcode_scan_icon_visible" -> {
                if (Locale.getDefault().language.lowercase()
                        .contains("ru") && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1
                ) {
                    if (PreferencesHelper.isQrCodeScanVisible(this)) {
                        ShortcutsHelper.installQrCodeScanShortcut(this)
                    } else {
                        ShortcutsHelper.removeQrCodeScanShortcut(this)
                    }
                }
            }

            PreferencesHelper.AUTORUN_DATABASE_CHECK -> {
                if (PreferencesHelper.getAutorunDatabaseCheck(this))
                    DatabaseMaintenanceWorker.runPeriodically(this)
                else
                    DatabaseMaintenanceWorker.cancelPeriodically(this)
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
                    quota.checkQuotaAndShowDialog(this@SettingsActivity)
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
            val period = sharedPreferences.getString(PreferencesHelper.AUTO_SYNC_PERIOD, "0")
                ?.toIntOrNull() ?: 0
            SynchronizationWorker.launchPeriodically(
                this,
                2.0.pow(period),
                sharedPreferences.getBoolean(
                    PreferencesHelper.AUTO_SYNC_WIFI_ONLY,
                    false
                )
            )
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
