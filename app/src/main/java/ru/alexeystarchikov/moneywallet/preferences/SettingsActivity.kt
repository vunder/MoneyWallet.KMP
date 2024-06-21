package ru.alexeystarchikov.moneywallet.preferences

import android.annotation.SuppressLint
import android.content.Intent
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.SignInHandlerActivity
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.SubscriptionHelper
import ru.alexeystarchikov.moneywallet.preferences.presentation.PreferencesScreen
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import javax.inject.Inject
import javax.inject.Named
import kotlin.math.pow

//val LocalBillingHelper =
//    staticCompositionLocalOf<BillingHelper> { error("No BillingHelper provided") }
//val LocalSubscriptionHelper =
//    staticCompositionLocalOf<SubscriptionHelper> { error("No SubscriptionHelper provided") }

@AndroidEntryPoint
class SettingsActivity :
    ComposableActivityBase(),
    OnSharedPreferenceChangeListener {
    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    @Inject
    lateinit var purchaseService: PurchaseService

    @Inject
    lateinit var licenseService: LicenseService

    @Inject
    @Named("GenericSync")
    lateinit var authWrapper: AuthLayerWrapper

    private var billingHelper: BillingHelper? = null
    private var subscriptionHelper: SubscriptionHelper? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (intent?.extras?.containsKey(SignInHandlerActivity.NOTIFICATION_ID) == true) {
            val notificationManager = NotificationManagerCompat.from(this)
            notificationManager.cancel(
                intent?.extras?.getInt(SignInHandlerActivity.NOTIFICATION_ID) ?: -1
            )
        }

        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)

        billingHelper = BillingHelper(this).apply {
            setOnPurchaseListener {
                preferenceAccessor.fulfillProVersion(it)
            }
        }
        subscriptionHelper = SubscriptionHelper(
            purchaseService = purchaseService,
            licenseService = licenseService,
            authWrapper = authWrapper,
            scope = lifecycleScope
        )
        if (savedInstanceState == null) {
            billingHelper?.onNewIntent(intent)
            subscriptionHelper?.onNewIntent(intent)
        }

        addOnNewIntentListener {
            billingHelper?.onNewIntent(it)
            subscriptionHelper?.onNewIntent(it)
        }
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            this.remove()
            onBackPressedDispatcher.onBackPressed()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        billingHelper?.onActivityResult(requestCode, data)
        subscriptionHelper?.onActivityResult(requestCode, data)
    }

    @Composable
    override fun ScreenContent() {
        CompositionLocalProvider(
//            LocalBillingHelper provides billingHelper!!,
//            LocalSubscriptionHelper provides subscriptionHelper!!
        ) {
            PreferencesScreen(
                onNavigateBack = { onBackPressedDispatcher.onBackPressed() }
            )
        }
    }

    @SuppressLint("VisibleForTests")
    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
        when (key) {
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

    private fun configureAutoSync(sharedPreferences: SharedPreferences) {
        val enabled = sharedPreferences.getBoolean(PreferencesHelper.SYNC_ENABLED, false)
        val autoSync = sharedPreferences.getBoolean(PreferencesHelper.AUTO_SYNC, false)
        if (enabled && autoSync) {
            val period = sharedPreferences.getInt(PreferencesHelper.AUTO_SYNC_PERIOD, 0)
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
}
