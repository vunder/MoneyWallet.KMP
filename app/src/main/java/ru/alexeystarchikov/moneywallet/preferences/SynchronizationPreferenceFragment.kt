package ru.alexeystarchikov.moneywallet.preferences

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.IntentSender
import android.graphics.drawable.AnimatedVectorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreference
import androidx.work.*
import com.android.billingclient.api.*
import com.google.android.material.snackbar.Snackbar
import com.huawei.hms.iap.*
import com.huawei.hms.iap.entity.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.fillOSProperties
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.SyncInfo
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.*
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.*
import java.text.DateFormat
import java.util.*
import java.util.concurrent.ExecutionException
import javax.inject.Inject
import kotlin.math.max

class SynchronizationPreferenceFragment : PreferenceFragmentCompat() {
    private var hasLicense: Boolean = false
    private var licenseData: LicenseStatusResponse? = null
    private var googleBillingClient: BillingClient? = null

    @Inject
    lateinit var msalWrapper: MSALWrapper

    @Inject
    lateinit var purchaseService: PurchaseService

    @Inject
    lateinit var selectMobileServiceType: SelectMobileServiceType

    @Inject
    lateinit var licenseService: LicenseService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // minimum SDK 30 (Android 11)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.prefs_sync_min_sdk_title)
                .setMessage(getString(R.string.prefs_sync_min_sdk_message, Build.VERSION.RELEASE))
                .setPositiveButton(R.string.dialog_ok, null)
                .setOnDismissListener { this.requireActivity().onBackPressed() }
                .setCancelable(false)
                .show()
            return
        }

        (activity?.application as App).appComponent.inject(this)

        if (activity?.intent?.extras?.getString("action") == "ResetLicense")
            runBlocking {
                licenseService.resetSavedLicense(requireContext())
            }

        msalWrapper.initialize(requireContext())
        updateLicenseStatus()

        lifecycleScope.launchWhenStarted {
            msalWrapper.state.collect {
                Log.d("Synchronization", "CurrentState=${it.name}")
                when {
                    it == AuthState.Unknown || it == AuthState.NeedToSignIn -> {
                        hideProgress()
                        findPreference<Preference>("sign_in")?.isEnabled = true
                    }
                    (it > AuthState.Unknown && it < AuthState.NeedToSignIn) || it == AuthState.SigningIn -> {
                        findPreference<Preference>("sign_in")?.isEnabled = false
                        showProgress(getString(R.string.prefs_sync_signing_in))
                    }
                    it == AuthState.SigningOut -> {
                        findPreference<Preference>("sign_out")?.isEnabled = false
                        showProgress(getString(R.string.prefs_sync_signing_out))
                    }
                    it == AuthState.SignedIn -> {
                        signedInState()
                        hideProgress()
                        if (licenseService.currentStatus == LicenseCheckState.NothingToDo) {
                            findPreference<Preference>("purchase_subscription")?.apply {
                                isVisible =
                                    msalWrapper.currentState == AuthState.SignedIn && licenseData?.isValid != true
                                isEnabled = true
                            }
                        }
                        if (licenseService.currentStatus == LicenseCheckState.Done && (!hasLicense || licenseData == null))
                            licenseService.refreshLicenceStatus(requireContext())
                        freeMonthDialog()
                    }
                    it == AuthState.SignedOut -> {
                        signedOutState()
                        updateLicenseStatus()
                        hideProgress()
                    }
                }
            }
        }
        lifecycleScope.launchWhenStarted {
            licenseService.status.collect {
                Log.d("Synchronization", "LicenseCheckState=${it.name}")
                when (it) {
                    in LicenseCheckState.GettingServerLicense..LicenseCheckState.RegettingServerLicense -> {
                        showProgress(getString(R.string.prefs_sync_license_getting_data))
                    }
                    LicenseCheckState.Done -> {
                        hideProgress()
                    }
                    LicenseCheckState.NothingToDo -> {
                        msalWrapper.initialize(requireActivity(), false)
                    }
                    else -> {
                        hasLicense = false
                    }
                }
            }
        }
        lifecycleScope.launchWhenStarted {
            licenseService.licenseStatus.collect {
                hasLicense = true
                licenseData = it
                updateLicenseStatus()
                freeMonthDialog()
            }
        }
        lifecycleScope.launchWhenStarted {
            licenseService.licenseDataStatus.filter { !it.succeed }.collect {
                error(it.error ?: "")
                if (it.statusCode == "401") {
                    msalWrapper.initialize(requireActivity(), true)
                }
            }
        }
        lifecycleScope.launchWhenStarted {
            licenseService.savedLicense(requireContext())?.let {
                licenseData = it
                hasLicense = true
                updateLicenseStatus()
            } ?: run {
                licenseService.refreshLicenceStatus(requireContext())
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        SynchronizationWorker.getWorkInfosLiveData(requireContext())
            .observe(viewLifecycleOwner) {
                val info = it.maxByOrNull { workInfo ->
                    max(
                        workInfo.progress.getLong(
                            BasicCoroutineWorker.LAST_EXECUTED_TIME,
                            0
                        ),
                        workInfo.outputData.getLong(
                            BasicCoroutineWorker.LAST_EXECUTED_TIME,
                            0
                        )
                    )
                } ?: return@observe
                val preference = findPreference<Preference>("sync_button") ?: return@observe

                val progress = info.progress.getInt(SynchronizationWorker.PROGRESS_VALUE, -1)
                val progressMessage =
                    info.progress.getString(SynchronizationWorker.PROGRESS_MESSAGE)
                preference.summary = when {
                    info.state.isFinished -> getString(R.string.prefs_sync_button_description)
                    !progressMessage.isNullOrEmpty() && progress >= 0 -> "$progressMessage…$progress%"
                    progress >= 0 -> "${getString(R.string.prefs_sync_button_progress)}$progress%"
                    !progressMessage.isNullOrEmpty() -> progressMessage
                    else -> getString(R.string.prefs_sync_button_progress)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    (preference.icon as? AnimatedVectorDrawable)?.let { iconDrawable ->
                        if (info.state.isFinished)
                            iconDrawable.stop()
                        else if (!iconDrawable.isRunning)
                            iconDrawable.start()
                    } ?: run {
                        preference.isEnabled = info.state.isFinished
                    }
                } else {
                    preference.isEnabled = info.state.isFinished
                }
            }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) =
        setPreferencesFromResource(R.xml.preferences_synchronization, rootKey)

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        when (preference.key) {
            "sign_in" -> {
                msalWrapper.initialize(requireActivity(), true)
                return true
            }
            "sign_out" -> {
                lifecycleScope.launch {
                    licenseService.resetSavedLicense(requireContext())
                }
                msalWrapper.signOut()
                hasLicense = false
                licenseData = null
                return true
            }
            "purchase_subscription" -> {
                selectMobileServiceType(SelectMobileServiceType.Case.Store)
                    .toSingle()
                    .subscribe({
                        if (it == MobileServiceType.Google)
                            createGoogleBilling()
                        else if (it == MobileServiceType.Huawei)
                            createHuaweiBilling()
                    }, {
                        CrashesHelper.logError(
                            it,
                            "SynchronizationPreferenceFragment.checkPurchase.selectMobileServiceType"
                        )
                        AlertDialog.Builder(requireContext())
                            .setTitle(R.string.transaction_set_location)
                            .setMessage(
                                getString(
                                    R.string.mobile_services_select_error,
                                    getString(R.string.mobile_services_store)
                                )
                            )
                            .setPositiveButton(R.string.dialog_ok, null)
                            .show()
                    })
                return true
            }
            "license_status" -> {
                if ((preference.summary ?: "").contains("401")) {
                    lifecycleScope.launch {
                        msalWrapper.signOut().filter { it }
                            .collect { msalWrapper.initialize(requireActivity(), true) }
                    }
                } else {
                    lifecycleScope.launch {
                        licenseService.refreshLicenceStatus(requireContext())
                    }
                }
            }
            "support_request" -> {
                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                    type = "plain/text"
                    putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
                    putExtra(
                        Intent.EXTRA_SUBJECT,
                        String.format(
                            "#MoneyWallet %s sync license support request",
                            BuildConfig.VERSION_NAME
                        )
                    )
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "DO NOT DELETE FOLLOWING DATA!!!\n\nLicense validity is ${licenseData?.validity} (id is ${licenseData?.id})\nUserId=${msalWrapper.userId}\n" +
                                "App ${BuildConfig.VERSION_NAME}\nAndroid ${Build.VERSION.RELEASE} SDK${Build.VERSION.SDK_INT}\n${Build.MANUFACTURER}, ${Build.MODEL} " +
                                "${if (PreferencesHelper.isProVersion(requireContext())) "Pro" else "(NoPro)"}\n\nDescribe your problem..."
                    )
                }
                startActivity(Intent.createChooser(emailIntent, "Send email..."))
            }
            PreferencesHelper.SYNC_ENABLED -> {
                val checked = (preference as? SwitchPreference)?.isChecked == true
                if (checked && licenseData?.isValid == true) {
                    // Check auto-sync
                    // Checking conflict with SharedData
                    if (PreferencesHelper.getSharedDataEnabled(requireContext())) {
                        AlertDialog.Builder(requireContext())
                            .setTitle(R.string.prefs_sync_shared_data_warning_title)
                            .setMessage(R.string.prefs_sync_shared_data_warning_message)
                            .setPositiveButton(R.string.prefs_sync_shared_data_warning_disable) { _, _ ->
                                PreferencesHelper.setSharedDataEnabled(
                                    requireContext(),
                                    false
                                )
                            }
                            .setNegativeButton(R.string.prefs_sync_shared_data_warning_leave, null)
                            .setNeutralButton(R.string.prefs_sync_shared_data_warning_reconfigure) { _, _ ->
                                requireActivity().intent.apply {
                                    putExtra("navigateTo", "shared_data_preferences")
                                    // Additional flag to disable "sync enabled check" dialog
                                    putExtra("fromSync", true)
                                }
                                requireActivity().onBackPressed()
                            }
                            .setCancelable(false)
                            .show()
                    }
                }
                findPreference<Preference>("auto_sync_section")?.isVisible = checked
                findPreference<Preference>("sync_button")?.isVisible = checked
            }
            "sync_button" -> {
                try {
                    val info = SynchronizationWorker.getWorkInfos(requireContext())
                    if (info.any { it.state == WorkInfo.State.RUNNING }) {
                        Snackbar.make(requireView(), "Already running sync", Snackbar.LENGTH_LONG)
                            .show()
                        return true
                    }
                } catch (ignored: ExecutionException) {
                }

                SynchronizationWorker.launchOnce(
                    requireContext(),
                    msalWrapper.userId,
                    msalWrapper.authHeader
                )
            }
        }
        return super.onPreferenceTreeClick(preference)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        hideProgress()
        destroyGoogleBillingClient()
    }

    private fun signedInState() {
        findPreference<Preference>("support_request")?.isVisible = true
        findPreference<Preference>("sign_in")?.apply {
            isEnabled = true
            isVisible = false
        }
        findPreference<Preference>("sign_out")?.apply {
            isEnabled = true
            isVisible = true
        }
        findPreference<Preference>("purchase_subscription")?.apply {
            isEnabled = true
            isVisible =
                msalWrapper.currentState == AuthState.SignedIn && licenseData?.isValid != true
        }
        findPreference<Preference>(PreferencesHelper.SYNC_ENABLED)?.apply {
            isEnabled = hasLicense && licenseData?.isValid == true
            isVisible = true
        }
        findPreference<Preference>("sync_manually")?.isVisible = true
        findPreference<Preference>("auto_sync")?.isEnabled = true
        val syncEnabled = PreferencesHelper.getSyncEnabled(context)
        findPreference<Preference>("auto_sync_section")?.isVisible = syncEnabled
        findPreference<Preference>("sync_button")?.isVisible = syncEnabled
    }

    private fun signedOutState() {
        findPreference<Preference>("support_request")?.isVisible = false
        findPreference<Preference>("sign_in")?.apply {
            isEnabled = true
            isVisible = true
        }
        findPreference<Preference>("sign_out")?.apply {
            isEnabled = true
            isVisible = false
        }
        findPreference<Preference>("purchase_subscription")?.apply {
            isVisible = false
        }
        findPreference<Preference>(PreferencesHelper.SYNC_ENABLED)?.apply {
            isEnabled = false
            isVisible = false
        }
        findPreference<Preference>("sync_manually")?.isVisible = false
        findPreference<Preference>("auto_sync")?.isEnabled = false
        findPreference<Preference>("auto_sync_section")?.isVisible = false
        findPreference<Preference>("sync_button")?.isVisible = false
    }

    private var progress: Snackbar? = null

    private fun showProgress(message: String) {
        if (progress == null) {
            progress = Snackbar.make(requireView(), message, Snackbar.LENGTH_INDEFINITE)
            val item = ProgressBar(context)
            (progress?.view?.findViewById<View>(com.google.android.material.R.id.snackbar_text)?.parent as? ViewGroup)?.addView(
                item,
                0
            )
            //(progress?.view as? Snackbar.SnackbarLayout)?.addView(ProgressBar(context), 0)
        } else
            progress?.setText(message)
        progress?.show()
    }

    private fun hideProgress() {
        progress?.dismiss()
        progress = null
    }

    private fun updateLicenseStatus() {
        val preference = findPreference<Preference>("license_status")
        findPreference<Preference>(PreferencesHelper.SYNC_ENABLED)?.isEnabled =
            hasLicense && licenseData?.isValid == true
        if (!hasLicense) {
            preference?.setTitle(R.string.prefs_sync_license_no_data)
            preference?.summary = null
            findPreference<Preference>("purchase_subscription")?.isVisible = true
        } else if (licenseData != null) {
            preference?.summary =
                getString(R.string.prefs_sync_license_purchased_from, licenseData!!.purchaseStore)
            findPreference<Preference>("purchase_subscription")?.apply {
                isEnabled = true
                isVisible = msalWrapper.currentState == AuthState.SignedIn && !licenseData!!.isValid
            }
            if (licenseData!!.isValid) {
                preference?.title = getString(
                    if (licenseData!!.isFree)
                        R.string.prefs_sync_license_free_license
                    else
                        R.string.prefs_sync_license_purchased_license,
                    DateFormat.getDateInstance(DateFormat.LONG).format(licenseData!!.expiresOn)
                )
            } else {
                preference?.title = getString(
                    when {
                        licenseData!!.validity == Validity.NotChecked ->
                            R.string.prefs_sync_license_not_approved
                        Calendar.getInstance(Locale.getDefault()).timeInMillis > licenseData!!.expiresOn.time ->
                            R.string.prefs_sync_license_expired
                        !licenseData!!.isActive ->
                            R.string.prefs_sync_license_not_active
                        else ->
                            R.string.prefs_sync_license_invalid
                    }
                )
            }
        } else if (msalWrapper.currentState == AuthState.SignedIn) {
            preference?.setTitle(R.string.prefs_sync_license_no_data)
            findPreference<Preference>("purchase_subscription")?.apply {
                isVisible =
                    msalWrapper.currentState == AuthState.SignedIn && licenseData?.isValid != true
                isEnabled = true
            }
        }
    }

    private fun createGoogleBilling() {
        destroyGoogleBillingClient()
        googleBillingClient = BillingClient.newBuilder(requireActivity())
            .setListener { billingResult, purchases ->
                var subscriptionPurchase: Purchase? = null
                if ((billingResult.responseCode == BillingClient.BillingResponseCode.OK || billingResult.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) && purchases != null) {
                    for (p in purchases) {
                        if (p.skus.contains(SyncInfo.SUBSCRIPTION_ID)) {
                            subscriptionPurchase = p
                            break
                        }
                    }
                }
                if (subscriptionPurchase != null) {
                    if (!subscriptionPurchase.isAcknowledged) {
                        val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(subscriptionPurchase.purchaseToken)
                        googleBillingClient?.acknowledgePurchase(acknowledgePurchaseParams.build()) {
                            if (it.responseCode == BillingClient.BillingResponseCode.OK)
                                googlePayComplete(
                                    subscriptionPurchase!!.orderId,
                                    subscriptionPurchase!!.isAutoRenewing,
                                    subscriptionPurchase!!.purchaseToken,
                                    subscriptionPurchase!!.signature,
                                    subscriptionPurchase!!.skus.first(),
                                    subscriptionPurchase!!.purchaseTime,
                                    subscriptionPurchase!!.originalJson,
                                    subscriptionPurchase!!.purchaseState,
                                    subscriptionPurchase!!.developerPayload
                                )
                        }
                    } else
                        googlePayComplete(
                            subscriptionPurchase.orderId,
                            subscriptionPurchase.isAutoRenewing,
                            subscriptionPurchase.purchaseToken,
                            subscriptionPurchase.signature,
                            subscriptionPurchase.skus.first(),
                            subscriptionPurchase.purchaseTime,
                            subscriptionPurchase.originalJson,
                            subscriptionPurchase.purchaseState,
                            subscriptionPurchase.developerPayload
                        )
                } else {
                    destroyGoogleBillingClient()
                }
            }
            .enablePendingPurchases()
            .build()
        googleBillingClient?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    var subscriptionPurchase: Purchase? = null
                    googleBillingClient!!.queryPurchasesAsync(BillingClient.SkuType.SUBS) { purchasesResult, purchasesList ->
                        if (purchasesResult.responseCode == BillingClient.BillingResponseCode.OK && purchasesList.isNotEmpty()) {
                            for (p in purchasesList) {
                                if (p.skus.contains(SyncInfo.SUBSCRIPTION_ID)) {
                                    subscriptionPurchase = p
                                    break
                                }
                            }
                        }
                        if (subscriptionPurchase != null)
                            if (!subscriptionPurchase!!.isAcknowledged) {
                                val acknowledgePurchaseParams =
                                    AcknowledgePurchaseParams.newBuilder()
                                        .setPurchaseToken(subscriptionPurchase!!.purchaseToken)
                                googleBillingClient?.acknowledgePurchase(acknowledgePurchaseParams.build()) { acknowledgeBillingResult ->
                                    if (acknowledgeBillingResult.responseCode == BillingClient.BillingResponseCode.OK)
                                        googlePayComplete(
                                            subscriptionPurchase!!.orderId,
                                            subscriptionPurchase!!.isAutoRenewing,
                                            subscriptionPurchase!!.purchaseToken,
                                            subscriptionPurchase!!.signature,
                                            subscriptionPurchase!!.skus.first(),
                                            subscriptionPurchase!!.purchaseTime,
                                            subscriptionPurchase!!.originalJson,
                                            subscriptionPurchase!!.purchaseState,
                                            subscriptionPurchase!!.developerPayload
                                        )
                                }
                            } else
                                googlePayComplete(
                                    subscriptionPurchase!!.orderId,
                                    subscriptionPurchase!!.isAutoRenewing,
                                    subscriptionPurchase!!.purchaseToken,
                                    subscriptionPurchase!!.signature,
                                    subscriptionPurchase!!.skus.first(),
                                    subscriptionPurchase!!.purchaseTime,
                                    subscriptionPurchase!!.originalJson,
                                    subscriptionPurchase!!.purchaseState,
                                    subscriptionPurchase!!.developerPayload
                                )
                        else
                            querySkuDetails()
                    }
                } else if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                    Snackbar.make(
                        requireView(),
                        R.string.prefs_purchase_google_error,
                        Snackbar.LENGTH_LONG
                    )
                        .setAction(R.string.prefs_purchase_google_sign_in) {
                            val appPackageName: String =
                                requireActivity().packageName // getPackageName() from Context or Activity object
                            try {
                                activity?.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("market://details?id=$appPackageName")
                                    )
                                )
                            } catch (anfe: ActivityNotFoundException) {
                                activity?.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://play.google.com/store/apps/details?id=$appPackageName")
                                    )
                                )
                            }
                        }
                        .show()
                    destroyGoogleBillingClient()
                } else {
                    error("purchase error ${billingResult.debugMessage} (code=${billingResult.responseCode})")
                }
            }

            override fun onBillingServiceDisconnected() {
                destroyGoogleBillingClient()
            }
        })
    }

    private fun querySkuDetails() {
        val skuDetailsParamsBuilder = SkuDetailsParams.newBuilder()
        val skuList: MutableList<String> = ArrayList()
        skuList.add(SyncInfo.SUBSCRIPTION_ID)
        skuDetailsParamsBuilder.setSkusList(skuList).setType(BillingClient.SkuType.SUBS)
        googleBillingClient!!.querySkuDetailsAsync(skuDetailsParamsBuilder.build()) { billingResult: BillingResult, list: List<SkuDetails>? ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val billingFlowParams = BillingFlowParams.newBuilder()
                    .setSkuDetails(list!!.first { it.sku == SyncInfo.SUBSCRIPTION_ID })
                    .build()
                googleBillingClient?.launchBillingFlow(requireActivity(), billingFlowParams)
            } else {
                error("Error while getting sku details " + billingResult.debugMessage)
            }
        }
    }

    private fun googlePayComplete(
        orderId: String,
        isAutoRenewal: Boolean,
        purchaseToken: String,
        signature: String,
        sku: String,
        purchaseTime: Long,
        originJson: String,
        purchaseState: Int,
        developerPayload: String
    ) {
        showProgress(getString(R.string.prefs_sync_license_finishing_google_purchase))
        lifecycleScope.launch {
            val response = purchaseService.googlePurchase(
                msalWrapper.authHeader,
                GooglePurchaseModel(
                    orderId,
                    isAutoRenewal,
                    purchaseToken,
                    signature,
                    sku,
                    purchaseTime,
                    originJson,
                    purchaseState,
                    developerPayload,
                    false
                )
            )
            delay(1000)
            hideProgress()
            if (response.succeed)
                findPreference<Preference>("license_status")?.setSummary(R.string.prefs_sync_license_error)
            licenseService.refreshLicenceStatus(requireContext())
        }
    }

    private fun destroyGoogleBillingClient() {
        googleBillingClient?.endConnection()
        googleBillingClient = null
    }

    private fun createHuaweiBilling() {
        Iap.getIapClient(activity)
            .isEnvReady
            .addOnSuccessListener {
                val req = OwnedPurchasesReq().apply {
                    priceType = IapClient.PriceType.IN_APP_SUBSCRIPTION
                }
                Iap.getIapClient(activity).obtainOwnedPurchases(req)
                    .addOnSuccessListener { pr: OwnedPurchasesResult ->
                        var purchased = false
                        if (pr.status.isSuccess && pr.itemList.contains(SyncInfo.HUAWEI_SUBSCRIPTION_ID)) {
                            val index = pr.itemList.indexOf(SyncInfo.HUAWEI_SUBSCRIPTION_ID)
                            val iapData = InAppPurchaseData(pr.inAppPurchaseDataList[index])
                            purchased =
                                iapData.purchaseState == InAppPurchaseData.PurchaseState.PURCHASED

                            if (purchased)
                                huaweiPayComplete(
                                    pr.inAppPurchaseDataList[index],
                                    pr.inAppSignature[index],
                                    iapData.price == 0L || iapData.productId == PreferencesHelper.PRO_VERSION_HMS
                                )
                        }
                        if (!purchased) {
                            launchHuaweiBilling()
                        }
                    }
                    .addOnFailureListener {
                        error("Error getting current purchases")
                        val properties =
                            hashMapOf<String, String>().apply { fillOSProperties(requireActivity()) }
                        CrashesHelper.logError(
                            it,
                            "SynchronizationPreferenceFragment.getIapClient.obtainOwnedPurchases",
                            properties
                        )
                    }
            }
            .addOnFailureListener { e ->
                if (e is IapApiException) {
                    if (e.status.hasResolution()) {
                        try {
                            e.status.startResolutionForResult(
                                this.activity,
                                111
                            )//Constant.REQUEST_CODE_LOGIN)
                        } catch (ex: IntentSender.SendIntentException) {
                            error("Cannot access AppGallery (${e.status.statusCode}: ${e.status.errorString})")
                            val properties = hashMapOf(
                                "SourceStatusCode" to e.statusCode.toString(),
                                "SourceStatusErrorString" to e.status.errorString,
                                "SourceStatusStatusMessage" to e.status.statusMessage,
                            ).apply { fillOSProperties(requireActivity()) }
                            CrashesHelper.logError(
                                e,
                                "SynchronizationPreferenceFragment.getIapClient.isEnvReady_resolution",
                                properties
                            )
                        }
                    } else {
                        when (e.status.statusCode) {
                            OrderStatusCode.ORDER_HWID_NOT_LOGIN -> {
                                error("You have to login to Huawei AppGallery account (${e.status.statusCode}: ${e.status.errorString})")
                            }
                            OrderStatusCode.ORDER_ACCOUNT_AREA_NOT_SUPPORTED -> {
                                error("This is unavailable in your country/region (${e.status.statusCode}: ${e.status.errorString})")
                            }
                            else -> {
                                error("Cannot access AppGallery (${e.status.statusCode}: ${e.status.errorString})")
                                val properties = hashMapOf(
                                    "Source" to "SynchronizationPreferenceFragment.getIapClient.isEnvReady_unknown",
                                    "StatusCode" to e.status.statusCode.toString(),
                                    "ErrorString" to e.status.errorString,
                                    "StatusMessage" to e.status.statusMessage,
                                    "HasResolution" to e.status.hasResolution().toString(),
                                ).apply { fillOSProperties(requireActivity()) }
                                CrashesHelper.logError(e, properties)
                            }
                        }
                    }
                } else {
                    error("Cannot access AppGallery (${e.message})")
                    val properties =
                        hashMapOf<String, String>().apply { fillOSProperties(requireActivity()) }
                    CrashesHelper.logError(
                        e,
                        "SynchronizationPreferenceFragment.getIapClient.isEnvReady",
                        properties
                    )
                }
            }
    }

    private fun launchHuaweiBilling() {
        val req = PurchaseIntentReq().apply {
            productId = SyncInfo.HUAWEI_SUBSCRIPTION_ID
            priceType = IapClient.PriceType.IN_APP_SUBSCRIPTION
        }
        Iap.getIapClient(activity).createPurchaseIntent(req)
            .addOnSuccessListener { purchaseIntentResult: PurchaseIntentResult ->
                if (purchaseIntentResult.status.hasResolution()) {
                    try {
                        // 6666 is an int constant defined by the developer.
                        purchaseIntentResult.status.startResolutionForResult(activity, 6666)
                    } catch (exp: IntentSender.SendIntentException) {
                        val properties = hashMapOf(
                            "StatusReturnCode" to purchaseIntentResult.returnCode.toString(),
                            "StatusErrMsg" to purchaseIntentResult.errMsg,
                            "StatusErrorString" to purchaseIntentResult.status.errorString,
                            "StatusStatusMessage" to purchaseIntentResult.status.statusMessage,
                        ).apply { fillOSProperties(requireActivity()) }
                        CrashesHelper.logError(
                            exp,
                            "SynchronizationPreferenceFragment.startResolutionForResult",
                            properties
                        )
                    }
                }
            }
            .addOnFailureListener { e ->
                CrashesHelper.logError(
                    e,
                    "SynchronizationPreferenceFragment.launchHuaweiBilling.createPurchaseIntent"
                )
            }
    }

    private fun huaweiPayComplete(
        purchaseData: String,
        purchaseSignature: String,
        isFree: Boolean
    ) {
        showProgress(getString(R.string.prefs_sync_license_finishing_huawei_purchase))

        lifecycleScope.launch {
            val response = purchaseService.huaweiPurchase(
                msalWrapper.authHeader,
                HuaweiPurchaseModel(purchaseData, purchaseSignature, isFree)
            )
            delay(1000)
            hideProgress()
            if (response.succeed)
                findPreference<Preference>("license_status")?.setSummary(R.string.prefs_sync_license_error)
            licenseService.refreshLicenceStatus(requireContext())
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)

        Log.d("HMS", data?.extras?.keySet()?.joinToString(",") { "$it=${data.extras?.get(it)}" }
            ?: "")

        if (requestCode == 6666) {
            if (data == null) {
                Toast.makeText(requireContext(), "No data", Toast.LENGTH_LONG).show()
                return
            }
            val purchaseResultInfo =
                Iap.getIapClient(activity).parsePurchaseResultInfoFromIntent(data)
            val inAppPurchaseData = purchaseResultInfo.inAppPurchaseData
            val inAppPurchaseDataSignature = purchaseResultInfo.inAppDataSignature
            when (purchaseResultInfo.returnCode) {
//                OrderStatusCode.ORDER_STATE_CANCEL -> {
//                }
//                OrderStatusCode.ORDER_STATE_FAILED -> {
//                }
                OrderStatusCode.ORDER_PRODUCT_OWNED, OrderStatusCode.ORDER_STATE_SUCCESS -> {
                    // pay success
                    val iapData = InAppPurchaseData(inAppPurchaseData)
                    huaweiPayComplete(
                        inAppPurchaseData,
                        inAppPurchaseDataSignature,
                        iapData.price == 0L || iapData.productId == PreferencesHelper.PRO_VERSION_HMS
                    )
                }
                OrderStatusCode.ORDER_STATE_CANCEL -> {
                    // Cancelled purchase
                    Toast.makeText(
                        requireContext(),
                        "You've cancelled the purchase process",
                        Toast.LENGTH_LONG
                    ).show()
                }
                else -> {
                    Toast.makeText(
                        requireContext(),
                        "Unknown result code ${purchaseResultInfo.returnCode} (${purchaseResultInfo.errMsg})",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        } else if (requestCode == 111 && data?.extras?.getInt("returnCode") == 0) {
            //After correct Huawei sign-in re-starting payment flow
            createHuaweiBilling()
        }
    }

    private fun error(message: String) {
        Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG).show()
    }

    private fun freeMonthDialog() {
        if (PreferencesHelper.proVersionStatus(requireContext()) != PreferencesHelper.PurchaseStatus.Purchased
            || licenseData?.isValid != false
            || licenseData?.hadFree != false
            || msalWrapper.currentState != AuthState.SignedIn
        )
            return

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.prefs_sync_free_title)
            .setMessage(R.string.prefs_sync_free_message)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.prefs_sync_free_agree) { _, _ ->
                selectMobileServiceType(SelectMobileServiceType.Case.Store)
                    .toSingle()
                    .subscribe({
                        lifecycleScope.launch {
                            // Purchase
                            if (it == MobileServiceType.Google) {
                                licenseService.getGooglePurchase(
                                    requireContext(),
                                    PreferencesHelper.PRO_VERSION
                                )?.let { purchase ->
                                    purchaseService.googlePurchase(
                                        msalWrapper.authHeader,
                                        GooglePurchaseModel(
                                            purchase.orderId,
                                            purchase.isAutoRenewing,
                                            purchase.purchaseToken,
                                            purchase.signature,
                                            purchase.skus.first(),
                                            purchase.purchaseTime,
                                            purchase.originalJson,
                                            purchase.purchaseState,
                                            purchase.developerPayload,
                                            isFree = true
                                        )
                                    )
                                }
                            } else if (it == MobileServiceType.Huawei) {
                                licenseService.getHuaweiPurchase(
                                    requireContext(),
                                    PreferencesHelper.PRO_VERSION_HMS
                                )?.let { purchase ->
                                    purchaseService.huaweiPurchase(
                                        msalWrapper.authHeader,
                                        HuaweiPurchaseModel(
                                            purchaseData = purchase.first,
                                            dataSignature = purchase.second,
                                            isFree = true
                                        )
                                    )
                                }
                            }
                            // Update license
                            licenseService.refreshLicenceStatus(requireContext())
                        }

                    }, {
                        CrashesHelper.logError(
                            it,
                            "SynchronizationPreferenceFragment.checkPurchase.selectMobileServiceType"
                        )
                        AlertDialog.Builder(requireContext())
                            .setTitle(R.string.transaction_set_location)
                            .setMessage(
                                getString(
                                    R.string.mobile_services_select_error,
                                    getString(R.string.mobile_services_store)
                                )
                            )
                            .setPositiveButton(R.string.dialog_ok, null)
                            .show()
                    })
            }
            .setCancelable(false)
            .show()
    }
}
