package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.Intent
import android.content.IntentSender.SendIntentException
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import com.android.billingclient.api.*
import com.google.android.material.snackbar.Snackbar
import com.huawei.hms.iap.Iap
import com.huawei.hms.iap.entity.*
import kotlinx.android.synthetic.main.fragment_application_about.*
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.util.*


class AppAboutFragment : Fragment() {
    private var billingClient: BillingClient? = null
    private val skuDetailsMap: MutableMap<String, SkuDetails> = HashMap()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_application_about, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (Locale.getDefault().language != "ru") {
            vk_image.visibility = View.GONE
        }
        vk_image.setOnClickListener { vkClick() }
        fb_image?.setOnClickListener { fbClick() }
        email.setOnClickListener { sendEmailClick() }
        checkVersionStatus()
    }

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
        if (PreferencesHelper.isProVersion(context)) {
            payComplete(true)
            purchase_status?.setText(R.string.prefs_about_purchase_status_true)
        } else {
            payComplete(false)
            createBillingClient()
        }
    }

    private fun createBillingClient() {
        /**
        if (GlobalEnvSetting.isHms()) {
            Iap.getIapClient(requireActivity()).isEnvReady
                    .addOnSuccessListener {
                        val req = OwnedPurchasesReq().apply {
                            priceType = 1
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
                        Snackbar.make(requireView(), "Cannot access AppGallery", Snackbar.LENGTH_LONG).show()
                        CrashesHelper.logError(e, "getIapClient.isEnvReady")
                    }
        } else {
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
                                    Toast.makeText(context, "Purchased $sku product", Toast.LENGTH_LONG).show()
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
                        /**
                        GlobalEnvSetting.useHms()
                        **/
                        createBillingClient()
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
        **/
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

    private fun launchBilling() {
        /**
        if (GlobalEnvSetting.isHms()) {
            val req = PurchaseIntentReq().apply {
                productId = PreferencesHelper.PRO_VERSION_HMS
                priceType = 1
            }
            Iap.getIapClient(requireContext()).createPurchaseIntent(req)
                    .addOnSuccessListener { purchaseIntentResult: PurchaseIntentResult ->
                        if (purchaseIntentResult.status.hasResolution()) {
                            try {
                                // 6666 is an int constant defined by the developer.
                                purchaseIntentResult.status.startResolutionForResult(activity, 6666)
                            } catch (exp: SendIntentException) {
                            }
                        }
                    }
        } else {
            skuDetailsMap[PreferencesHelper.PRO_VERSION]?.let {
                val billingFlowParams = BillingFlowParams.newBuilder()
                        .setSkuDetails(it)
                        .build()
                billingClient?.launchBillingFlow(requireActivity(), billingFlowParams)
            }
        }
        **/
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

    companion object {
        fun newInstance(): AppAboutFragment {
            val fragment = AppAboutFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}