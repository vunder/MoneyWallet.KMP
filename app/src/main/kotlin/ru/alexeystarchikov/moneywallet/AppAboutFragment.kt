package ru.alexeystarchikov.moneywallet

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import com.android.billingclient.api.*
import com.google.android.material.snackbar.Snackbar
import com.huawei.hms.iap.Iap
import com.huawei.hms.iap.IapApiException
import com.huawei.hms.iap.IapClient
import com.huawei.hms.iap.entity.*
import kotlinx.android.synthetic.main.fragment_application_about.*
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.FragmentApplicationAboutBinding
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.util.*
import javax.inject.Inject

class AppAboutFragment : Fragment() {
    @Inject
    lateinit var selectMobileServiceType: SelectMobileServiceType

    private var billingClient: BillingClient? = null
    private val skuDetailsMap: MutableMap<String, SkuDetails> = HashMap()
    private var _binding: FragmentApplicationAboutBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = FragmentApplicationAboutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (Locale.getDefault().language != "ru") {
            binding.vkImage.visibility = View.GONE
        }
        binding.vkImage.setOnClickListener { vkClick() }
        binding.fbImage.setOnClickListener { fbClick() }
        binding.email.setOnClickListener { sendEmailClick() }
        checkVersionStatus()
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 6666) {
            if (data == null) {
                setCurrentStatus(false, context)
                return
            }
            val purchaseResultInfo = Iap.getIapClient(requireContext()).parsePurchaseResultInfoFromIntent(data)
            when (purchaseResultInfo.returnCode) {
//                OrderStatusCode.ORDER_STATE_CANCEL -> {
//                }
//                OrderStatusCode.ORDER_STATE_FAILED -> {
//                }
                OrderStatusCode.ORDER_PRODUCT_OWNED -> setCurrentStatus(true, context)
                OrderStatusCode.ORDER_STATE_SUCCESS -> {
                    // pay success.
                    setCurrentStatus(true, context)
//                    val inAppPurchaseData = purchaseResultInfo.inAppPurchaseData
//                    val inAppPurchaseDataSignature = purchaseResultInfo.inAppDataSignature
                }
                else -> setCurrentStatus(false, context)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun vkClick() {
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.prefs_app_web_site_vk)))
        startActivity(browserIntent)
    }

    private fun fbClick() {
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.prefs_app_web_site_fb)))
        startActivity(browserIntent)
    }

    private fun sendEmailClick() {
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            type = "plain/text"
            putExtra(Intent.EXTRA_EMAIL, arrayOf("wp7apps@mail.ru"))
            putExtra(Intent.EXTRA_SUBJECT, String.format("#MoneyWallet %s support request", BuildConfig.VERSION_NAME))
            putExtra(Intent.EXTRA_TEXT, String.format(Locale.getDefault(), "App %s\nAndroid %s SDK%d\n%s, %s", BuildConfig.VERSION_NAME, Build.VERSION.RELEASE, Build.VERSION.SDK_INT, Build.MANUFACTURER, Build.MODEL))
        }
        startActivity(Intent.createChooser(emailIntent, "Send email..."))
    }

    private fun checkVersionStatus() {
        val purchased = PreferencesHelper.proVersionStatus(context)
        if (purchased == PreferencesHelper.PurchaseStatus.Unknown)
            createBillingClient()

        if (purchased == PreferencesHelper.PurchaseStatus.Purchased) {
            payComplete(true)
            purchase_status?.setText(R.string.prefs_about_purchase_status_true)
        } else {
            payComplete(false)
        }
    }

    private fun createBillingClient() {
        selectMobileServiceType(SelectMobileServiceType.Case.Store)
            .toSingle()
            .subscribe({
                if (it == MobileServiceType.Google)
                    createGoogleBilling()
                else if (it == MobileServiceType.Huawei)
                    createHuaweiBilling()
            }, {
                CrashesHelper.logError(it, "AppAboutFragment.selectMobileServiceType")
                AlertDialog.Builder(requireActivity())
                    .setTitle(R.string.transaction_set_location)
                    .setMessage(getString(R.string.mobile_services_select_error, getString(R.string.mobile_services_store)))
                    .setPositiveButton(R.string.dialog_ok, null)
                    .show()
            })
    }

    private fun createGoogleBilling() {
        billingClient?.endConnection()
        billingClient = BillingClient.newBuilder(requireContext())
            .setListener { billingResult: BillingResult, list: List<Purchase>? ->
                var purchased = false
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && list != null) {
                    for (p in list) {
                        val sku = p.sku
                        if (sku == PreferencesHelper.PRO_VERSION) {
                            purchased = true
                            break
                        } else {
                            Snackbar.make(requireView(), "Purchased $sku product", Snackbar.LENGTH_LONG).show()
                        }
                    }
                } else if (billingResult.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
                    purchased = true
                }
                setCurrentStatus(purchased, context)
            }
            .enablePendingPurchases()
            .build()
        billingClient?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                var purchased = false
                val purchasesResult = billingClient?.queryPurchases(BillingClient.SkuType.INAPP)
                if (purchasesResult?.responseCode == BillingClient.BillingResponseCode.OK) {
                    purchasesResult.purchasesList?.let {
                        for (p in it) {
                            val sku = p.sku
                            if (sku == PreferencesHelper.PRO_VERSION) {
                                purchased = p.isAcknowledged
                                break
                            }
                        }
                    }
                } else if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                    Snackbar.make(requireView(), R.string.prefs_purchase_google_error, Snackbar.LENGTH_LONG)
                        .setAction(R.string.prefs_purchase_google_sign_in) {
                            val appPackageName: String = requireContext().packageName // getPackageName() from Context or Activity object
                            try {
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$appPackageName")))
                            } catch (anfe: ActivityNotFoundException) {
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$appPackageName")))
                            }
                        }
                        .show()
                    /**
                    GlobalEnvSetting.useHms()
                    createBillingClient()
                     **/
                    return
                }
                if (purchased) {
                    payComplete(true)
                } else {
                    querySkuDetails()
                }
            }

            override fun onBillingServiceDisconnected() {
//                billingClient.startConnection(this);
            }
        })
    }

    private fun createHuaweiBilling() {
        Iap.getIapClient(requireActivity()).isEnvReady
            .addOnSuccessListener {
                val req = OwnedPurchasesReq().apply {
                    priceType = IapClient.PriceType.IN_APP_NONCONSUMABLE
                }
                Iap.getIapClient(activity).obtainOwnedPurchases(req)
                    .addOnSuccessListener { pr: OwnedPurchasesResult ->
                        InAppPurchaseData(pr.inAppPurchaseDataList.first()).purchaseState
                        var purchased = false
                        if (pr.status.isSuccess && pr.itemList.contains(PreferencesHelper.PRO_VERSION_HMS)) {
                            val index = pr.itemList.indexOf(PreferencesHelper.PRO_VERSION_HMS)
                            val iapData = InAppPurchaseData(pr.inAppPurchaseDataList[index])
                            purchased = iapData.purchaseState == InAppPurchaseData.PurchaseState.PURCHASED
                        }
                        setCurrentStatus(purchased, context)
                    }
                    .addOnFailureListener {
                        payComplete(false)
                        CrashesHelper.logError(it, "getIapClient.obtainOwnedPurchases")
                    }
            }
            .addOnFailureListener { e ->
                if (e is IapApiException) {
                    val message = when (e.status.statusCode) {
                        OrderStatusCode.ORDER_HWID_NOT_LOGIN -> "Cannot access AppGallery (${e.status.statusCode}: ${e.status.errorString})"
                        OrderStatusCode.ORDER_ACCOUNT_AREA_NOT_SUPPORTED -> "This is unavailable in your country/region."
                        else -> "Cannot access AppGallery (${e.status.statusCode}: ${e.status.errorString})"
                    }
                    Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG).show()
                } else {
                    Snackbar.make(requireView(), "Cannot access AppGallery (${e.message})", Snackbar.LENGTH_LONG).show()
                }
                CrashesHelper.logError(e, "getIapClient.isEnvReady")
            }
    }

    private fun querySkuDetails() {
        val skuDetailsParamsBuilder = SkuDetailsParams.newBuilder()
        val skuList: MutableList<String> = ArrayList()
        skuList.add(PreferencesHelper.PRO_VERSION)
        skuDetailsParamsBuilder.setSkusList(skuList).setType(BillingClient.SkuType.INAPP)
        billingClient?.querySkuDetailsAsync(skuDetailsParamsBuilder.build()) { billingResult: BillingResult, list: List<SkuDetails>? ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && list != null) {
                for (skuDetails in list) {
                    skuDetailsMap[skuDetails.sku] = skuDetails
                    if (skuDetails.sku == PreferencesHelper.PRO_VERSION) {
                        payComplete(true)
                    }
                }
            }
        }
    }

    private fun setCurrentStatus(purchased: Boolean, context: Context?) {
        payComplete(purchased)
        if (purchased) {
            context.let {
                val preferences = PreferenceManager.getDefaultSharedPreferences(it)
                preferences.edit()
                    .putBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, true)
                    .apply()
            }
        }
    }

    private fun payComplete(completed: Boolean) {
        purchase_status?.setText(if (completed) R.string.prefs_about_purchase_status_true else R.string.prefs_about_purchase_status_false)
        context?.let {
            purchase_status?.setTextColor(
                if (completed)
                    android.R.attr.textColor
                else
                    ContextCompat.getColor(it, R.color.colorPrimary)
            )
        }
        if (completed) purchase_status?.setOnClickListener(null) else purchase_status?.setOnClickListener { _ -> launchBilling() }
    }

    private fun launchBilling() {
        selectMobileServiceType(SelectMobileServiceType.Case.Store).subscribe({
            if (it == MobileServiceType.Google)
                launchGoogleBilling()
            else if (it == MobileServiceType.Huawei)
                launchHuaweiBilling()
        }, {
            CrashesHelper.logError(it, "AppAboutFragment.selectMobileServiceType")
            AlertDialog.Builder(requireActivity())
                .setTitle(R.string.transaction_set_location)
                .setMessage(getString(R.string.mobile_services_select_error, getString(R.string.mobile_services_store)))
                .setPositiveButton(R.string.dialog_ok, null)
                .show()
        })
    }

    private fun launchGoogleBilling() {
        skuDetailsMap[PreferencesHelper.PRO_VERSION]?.let {
            val billingFlowParams = BillingFlowParams.newBuilder()
                .setSkuDetails(it)
                .build()
            billingClient?.launchBillingFlow(requireActivity(), billingFlowParams)
        } ?: run {
            createGoogleBilling()
        }
    }

    private fun launchHuaweiBilling() {
        val req = PurchaseIntentReq().apply {
            productId = PreferencesHelper.PRO_VERSION_HMS
            priceType = IapClient.PriceType.IN_APP_NONCONSUMABLE
        }
        Iap.getIapClient(requireContext()).createPurchaseIntent(req)
            .addOnSuccessListener { purchaseIntentResult: PurchaseIntentResult ->
                if (purchaseIntentResult.status.hasResolution()) {
                    try {
                        // 6666 is an int constant defined by the developer.
                        purchaseIntentResult.status.startResolutionForResult(activity, 6666)
                    } catch (exp: IntentSender.SendIntentException) {
                        CrashesHelper.logError(exp, "launchHuaweiBilling.startResolutionForResult")
                    }
                }
            }
    }

    companion object {
        fun newInstance(): AppAboutFragment {
            val fragment = AppAboutFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
