package ru.alexeystarchikov.moneywallet

import android.content.Intent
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
import kotlinx.android.synthetic.main.fragment_application_about.*
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.util.*
import javax.inject.Inject

class AppAboutFragment : Fragment() {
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

    private var billingClient: BillingClient? = null
    private fun createBillingClient() {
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
                    payComplete(purchased)
                    if (purchased) {
                        (activity?.application as App).activity.let {
                            val preferences = PreferenceManager.getDefaultSharedPreferences(it)
                            preferences.edit()
                                    .putBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, true)
                                    .apply()
                        }
                    }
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

    private val skuDetailsMap: MutableMap<String, SkuDetails> = HashMap()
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

    private fun launchBilling() {
        skuDetailsMap[PreferencesHelper.PRO_VERSION]?.let {
            val billingFlowParams = BillingFlowParams.newBuilder()
                    .setSkuDetails(it)
                    .build()
            activity?.let { it1 -> billingClient?.launchBillingFlow(it1, billingFlowParams) }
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

    companion object {
        fun newInstance(): AppAboutFragment {
            val fragment = AppAboutFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}