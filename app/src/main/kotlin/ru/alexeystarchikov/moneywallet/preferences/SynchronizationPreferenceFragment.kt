package ru.alexeystarchikov.moneywallet.preferences

import android.content.Intent
import android.content.IntentSender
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
import com.google.android.material.snackbar.Snackbar
import com.huawei.hms.iap.*
import com.huawei.hms.iap.entity.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.fillOSProperties
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Validity
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import java.text.DateFormat
import javax.inject.Inject

class SynchronizationPreferenceFragment : PreferenceFragmentCompat() {
    private val subscriptionId = "sync_test_subscription_week"
    private lateinit var licenseData: DataResponse<LicenseStatusResponse>

    @Inject
    lateinit var msalWrapper: MSALWrapper

    @Inject
    lateinit var purchaseService: PurchaseService

    @Inject
    lateinit var selectMobileServiceType: SelectMobileServiceType

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)

        updateLicenseStatus()
        msalWrapper.initialize(requireActivity(), false)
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
                        getLicenseStatus()
                    }
                    it == AuthState.SignedOut -> {
                        signedOutState()
                        hideProgress()
                    }
                }
            }
        }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences_synchronization, rootKey)
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        when (preference.key) {
            "sign_in" -> {
                msalWrapper.initialize(requireActivity(), true)
                return true
            }
            "sign_out" -> {
                msalWrapper.signOut()
                return true
            }
            "purchase_subscription" -> {
                selectMobileServiceType(SelectMobileServiceType.Case.Store)
                        .toSingle()
                        .subscribe({
//                        if (it == MobileServiceType.Google)
//                            createGoogleBilling()
//                        else if (it == MobileServiceType.Huawei)
                            createHuaweiBilling()
                        }, {
                            CrashesHelper.logError(it, "SynchronizationPreferenceFragment.checkPurchase.selectMobileServiceType")
                            AlertDialog.Builder(requireContext())
                                    .setTitle(R.string.transaction_set_location)
                                    .setMessage(getString(R.string.mobile_services_select_error, getString(R.string.mobile_services_store)))
                                    .setPositiveButton(R.string.dialog_ok, null)
                                    .show()
                        })
                return true
            }
        }
        return super.onPreferenceTreeClick(preference)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        hideProgress()
    }

    private fun signedInState() {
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
            isVisible = true
        }
        findPreference<Preference>("sync_enabled")?.apply {
            isEnabled = false
            isVisible = true
        }
    }

    private fun signedOutState() {
        findPreference<Preference>("sign_in")?.apply {
            isEnabled = true
            isVisible = true
        }
        findPreference<Preference>("sign_out")?.apply {
            isEnabled = true
            isVisible = false
        }
        findPreference<Preference>("purchase_subscription")?.apply {
            isEnabled = true
            isVisible = false
        }
        findPreference<Preference>("sync_enabled")?.apply {
            isVisible = false
        }
    }

    private var progress: Snackbar? = null

    private fun showProgress(message: String) {
        if (progress == null) {
            progress = Snackbar.make(requireView(), message, Snackbar.LENGTH_INDEFINITE)
            val item = ProgressBar(context)
            (progress?.view?.findViewById<View>(com.google.android.material.R.id.snackbar_text)?.parent as? ViewGroup)?.addView(item, 0)
            //(progress?.view as? Snackbar.SnackbarLayout)?.addView(ProgressBar(context), 0)
        } else
            progress?.setText(message)
        progress?.show()
    }

    private fun hideProgress() {
        progress?.dismiss()
        progress = null
    }

    private fun getLicenseStatus() {
        lifecycleScope.launch {
            showProgress("Getting license information")
            licenseData = purchaseService.licenseStatus(msalWrapper.authHeader)
            hideProgress()
            updateLicenseStatus()
        }
    }

    private fun updateLicenseStatus() {
        val preference = findPreference<Preference>("license_status")
        if (!::licenseData.isInitialized)
            preference?.setTitle(R.string.prefs_sync_license_no_data)
        else if (licenseData.succeed) {
            if (licenseData.data == null)
                preference?.setTitle(R.string.prefs_sync_license_no_data)
            else {
                preference?.summary = getString(R.string.prefs_sync_license_purchased_from, licenseData.data!!.purchaseStore)
                if (licenseData.data!!.isValid) {
                    preference?.title = getString(
                            if (licenseData.data!!.isFree)
                                R.string.prefs_sync_license_free_license
                            else
                                R.string.prefs_sync_license_purchased_license,
                            DateFormat.getDateInstance(DateFormat.LONG).format(licenseData.data!!.expiresOn)
                    )
                } else {
                    preference?.title = getString(
                            if (licenseData.data!!.validity < Validity.Valid)
                                R.string.prefs_sync_license_not_approved
                            else
                                R.string.prefs_sync_license_expired
                    )
                }
            }
        } else {
            preference?.title = "Error while getting license"
            preference?.summary = licenseData.error
        }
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
                                if (pr.status.isSuccess && pr.itemList.contains(subscriptionId)) {
                                    val index = pr.itemList.indexOf(subscriptionId)
                                    val iapData = InAppPurchaseData(pr.inAppPurchaseDataList[index])
                                    purchased = iapData.purchaseState == InAppPurchaseData.PurchaseState.PURCHASED

                                    if (purchased)
                                        payComplete(pr.inAppPurchaseDataList[index], pr.inAppSignature[index], iapData.price == 0L)
                                }
                                if (!purchased) {
                                    launchHuaweiBilling()
                                }
                            }
                            .addOnFailureListener {
                                error("Error getting current purchases")
                                val properties = hashMapOf<String, String>().apply { fillOSProperties(requireActivity()) }
                                CrashesHelper.logError(it, "SynchronizationPreferenceFragment.getIapClient.obtainOwnedPurchases", properties)
                            }
                }
                .addOnFailureListener { e ->
                    if (e is IapApiException) {
                        if (e.status.hasResolution()) {
                            try {
                                e.status.startResolutionForResult(this.activity, 111)//Constant.REQUEST_CODE_LOGIN)
                            } catch (ex: IntentSender.SendIntentException) {
                                error("Cannot access AppGallery (${e.status.statusCode}: ${e.status.errorString})")
                                val properties = hashMapOf(
                                        "SourceStatusCode" to e.statusCode.toString(),
                                        "SourceStatusErrorString" to e.status.errorString,
                                        "SourceStatusStatusMessage" to e.status.statusMessage,
                                ).apply { fillOSProperties(requireActivity()) }
                                CrashesHelper.logError(e, "SynchronizationPreferenceFragment.getIapClient.isEnvReady_resolution", properties)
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
                        val properties = hashMapOf<String, String>().apply { fillOSProperties(requireActivity()) }
                        CrashesHelper.logError(e, "SynchronizationPreferenceFragment.getIapClient.isEnvReady", properties)
                    }
                }
    }

    private fun launchHuaweiBilling() {
        val req = PurchaseIntentReq().apply {
            productId = subscriptionId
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
                            CrashesHelper.logError(exp, "SynchronizationPreferenceFragment.startResolutionForResult", properties)
                        }
                    }
                }
    }

    private fun payComplete(purchaseData: String, purchaseSignature: String, isFree: Boolean) {
        Toast.makeText(requireContext(), "Pay complete", Toast.LENGTH_LONG).show()

        lifecycleScope.launch {
            val response = purchaseService.huaweiPurchase(msalWrapper.authHeader, purchaseData, purchaseSignature, isFree)
            Toast.makeText(requireContext(), response.toString(), Toast.LENGTH_LONG).show()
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
            val purchaseResultInfo = Iap.getIapClient(activity).parsePurchaseResultInfoFromIntent(data)
            val inAppPurchaseData = purchaseResultInfo.inAppPurchaseData
            val inAppPurchaseDataSignature = purchaseResultInfo.inAppDataSignature
            when (purchaseResultInfo.returnCode) {
//                OrderStatusCode.ORDER_STATE_CANCEL -> {
//                }
//                OrderStatusCode.ORDER_STATE_FAILED -> {
//                }
                OrderStatusCode.ORDER_PRODUCT_OWNED, OrderStatusCode.ORDER_STATE_SUCCESS -> {
                    // pay success.
                    payComplete(inAppPurchaseData, inAppPurchaseDataSignature, true)
                }
                OrderStatusCode.ORDER_STATE_CANCEL -> {
                    // Cancelled purchase
                    Toast.makeText(requireContext(), "You've cancelled the purchase process", Toast.LENGTH_LONG).show()
                }
                else -> {
                    Toast.makeText(requireContext(), "Unknown result code ${purchaseResultInfo.returnCode} (${purchaseResultInfo.errMsg})", Toast.LENGTH_LONG).show()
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
}
