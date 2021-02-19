package ru.alexeystarchikov.moneywallet.preferences

import android.content.Intent
import android.content.IntentSender
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.google.android.material.snackbar.Snackbar
import com.huawei.hms.iap.*
import com.huawei.hms.iap.entity.*
import com.microsoft.identity.client.*
import com.microsoft.identity.client.exception.MsalClientException
import com.microsoft.identity.client.exception.MsalException
import com.microsoft.identity.client.exception.MsalUiRequiredException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.fillOSProperties
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Validity
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import java.text.DateFormat
import javax.inject.Inject

class SynchronizationPreferenceFragment : PreferenceFragmentCompat() {
    private val subscriptionId = "sync_test_subscription_week"
    private val scopes = arrayOf("api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Sync", "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Purchases")
    private val tenant = "common"//"7c04df0e-c4b8-4960-a04f-18bdddabbc4b"
    private val authority = "https://login.microsoftonline.com/$tenant"
    private var msalApp: ISingleAccountPublicClientApplication? = null
    private var token: String = ""

    @Inject
    lateinit var msalWrapper: MSALWrapper

    @Inject
    lateinit var purchaseService: PurchaseService

    @Inject
    lateinit var selectMobileServiceType: SelectMobileServiceType

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)

        msalWrapper.initialize(requireActivity(), false)
        lifecycleScope.launchWhenResumed {
            msalWrapper.state.collect { Log.d("Synchronization", "CurrentState=${it.name}") }
        }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences_synchronization, rootKey)
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        when (preference.key) {
            "sign_in" -> {
                signInFlow()
                return true
            }
            "sign_out" -> {
                signOutFlow()
                return true
            }
            "buy" -> {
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

    private fun signInFlow() {
        findPreference<Preference>("sign_in")?.isEnabled = false
        view?.findViewById<View>(R.id.progress)?.apply {
            visibility = View.VISIBLE
            findViewById<TextView>(R.id.title)?.setText(R.string.prefs_sync_signing_in)
        }
        //PublicClientApplication.createSingleAccountPublicClientApplication(requireContext(), R.raw.auth_config_single_account)
        PublicClientApplication.createSingleAccountPublicClientApplication(
                requireContext(),
                R.raw.auth_config_single_account,
                appCreatedListener)
    }

    private fun signOutFlow() {
        findPreference<Preference>("sign_out")?.isEnabled = false
        view?.findViewById<View>(R.id.progress)?.apply {
            visibility = View.VISIBLE
            findViewById<TextView>(R.id.title)?.setText(R.string.prefs_sync_signing_out)
        }
        msalApp?.signOut(signOutListener)
    }

    private val appCreatedListener: IPublicClientApplication.ISingleAccountApplicationCreatedListener
        get() = object : IPublicClientApplication.ISingleAccountApplicationCreatedListener {
            override fun onCreated(app: ISingleAccountPublicClientApplication) {
                msalApp = app
                loadAccount()
            }

            override fun onError(exception: MsalException) {
                findPreference<Preference>("sign_in")?.isEnabled = true
                view?.findViewById<View>(R.id.progress)?.apply {
                    visibility = View.GONE
                }
                exception.log()
                error("Error while trying to sign-in\n${exception.message}")
            }
        }

    private val silentTokenListener: SilentAuthenticationCallback
        get() = object : SilentAuthenticationCallback {
            override fun onSuccess(authenticationResult: IAuthenticationResult) {
                Snackbar.make(requireView(), "OK with silent auth", Snackbar.LENGTH_LONG).show()
                token = authenticationResult.accessToken
                signedInState()
            }

            override fun onError(exception: MsalException) {
                if (exception is MsalUiRequiredException) {
                    msalApp?.signIn(requireActivity(), null, scopes, authenticationListener)
                } else {
                    exception.log()
                    findPreference<Preference>("sign_in")?.isEnabled = true
                    view?.findViewById<View>(R.id.progress)?.apply {
                        visibility = View.GONE
                    }
                }
            }
        }

    private val authenticationListener: AuthenticationCallback
        get() = object : AuthenticationCallback {
            override fun onSuccess(authenticationResult: IAuthenticationResult) {
                Snackbar.make(requireView(), "OK with interactive auth", Snackbar.LENGTH_LONG).show()
                token = authenticationResult.accessToken
            }

            override fun onError(exception: MsalException) {
                if (exception is MsalClientException)
                    msalApp?.acquireTokenSilentAsync(scopes, authority, silentTokenListener)
                else {
                    exception.log()
                    error("Sign-in error\n${exception.message}")
                    view?.findViewById<View>(R.id.progress)?.apply {
                        visibility = View.GONE
                    }
                }
            }

            override fun onCancel() {
            }
        }

    private val signOutListener: ISingleAccountPublicClientApplication.SignOutCallback
        get() = object : ISingleAccountPublicClientApplication.SignOutCallback {
            override fun onSignOut() {
                msalApp = null
                token = ""
                signedOutState()
            }

            override fun onError(exception: MsalException) {
                exception.log()
                error("Sign-out error\n${exception.message}")
                signedOutState()
            }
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
        view?.findViewById<View>(R.id.progress)?.apply {
            visibility = View.GONE
        }
        getLicenseStatus()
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
        view?.findViewById<View>(R.id.progress)?.apply {
            visibility = View.GONE
        }
    }

    private fun getLicenseStatus() {
        lifecycleScope.launch {
            val license = purchaseService.licenseStatus(token)
            val preference = findPreference<Preference>("license_status")
            if (license.succeed) {
                preference?.summary = "Purchased from: ${license.data!!.purchaseStore}"
                if (license.data.isValid) {
                    preference?.title = if (license.data.isFree)
                        "Free subscription, expires at:: ${DateFormat.getDateInstance(DateFormat.LONG).format(license.data.expiresOn)}"
                    else
                        "Expires at: ${license.data.expiresOn}"
                } else {
                    preference?.title = if (license.data.validity < Validity.Valid)
                        "Server license is invalid: license was not approved"
                    else
                        "Subscription expired"
                }
            } else {
                preference?.title = "Error while getting license"
                preference?.summary = license.error
            }
        }
    }

    private fun loadAccount() {
        msalApp?.getCurrentAccountAsync(currentAccountListener)
    }

    private val currentAccountListener: ISingleAccountPublicClientApplication.CurrentAccountCallback
        get() = object : ISingleAccountPublicClientApplication.CurrentAccountCallback {
            override fun onAccountLoaded(account: IAccount?) {
                if (account == null)
                    msalApp?.signIn(requireActivity(), null, scopes, authenticationListener)
                else
                    msalApp?.acquireTokenSilentAsync(scopes, authority, silentTokenListener)
            }

            override fun onAccountChanged(priorAccount: IAccount?, currentAccount: IAccount?) {
                if (currentAccount == null)
                    msalApp?.signIn(requireActivity(), null, scopes, authenticationListener)
                else
                    msalApp?.acquireTokenSilentAsync(scopes, authority, silentTokenListener)
            }

            override fun onError(excepion: MsalException) {
                excepion.log()
                error("Error while loading account")
                view?.findViewById<View>(R.id.progress)?.apply {
                    visibility = View.GONE
                }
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
            val response = purchaseService.huaweiPurchase(token, purchaseData, purchaseSignature, isFree)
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

    private fun MsalException.log() {
        val properties = hashMapOf<String, String>(
                "exceptionClassName" to this::class.java.name,
                "errorCode" to this.errorCode,
                "msg" to (this.message ?: ""),
                "speRing" to (this.speRing ?: ""),
                "refreshTokenAge" to (this.refreshTokenAge ?: ""),
                "cliTelemErrorCode" to (this.cliTelemErrorCode ?: ""),
                "cliTelemSubErrorCode" to (this.cliTelemSubErrorCode ?: ""),
                "correlationId" to (this.correlationId ?: ""),
                "exceptionName" to this.exceptionName
        )
        if (this is com.microsoft.identity.client.exception.MsalDeclinedScopeException) {
            properties["declinedScopes"] = this.declinedScopes.joinToString(",")
            properties["grantedScopes"] = this.grantedScopes.joinToString(",")
        }
        if (this is com.microsoft.identity.client.exception.MsalServiceException) {
            properties["httpStatusCode"] = this.httpStatusCode.toString()
        }
        if (this is com.microsoft.identity.client.exception.MsalIntuneAppProtectionPolicyRequiredException) {
            properties["accountUpn"] = this.accountUpn
            properties["accountUserId"] = this.accountUserId
            properties["authorityUrl"] = this.authorityUrl
            properties["tenantId"] = this.tenantId
        }
        if (this is com.microsoft.identity.client.exception.MsalArgumentException) {
            properties["operationName"] = this.operationName
            properties["argumentName"] = this.argumentName
        }
        CrashesHelper.logError(this, properties)
    }
}
