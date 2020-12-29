package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.huawei.hms.iap.Iap
import com.huawei.hms.iap.entity.*
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.FragmentApplicationAboutBinding
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.util.*
import javax.inject.Inject

class AppAboutFragment : Fragment() {
    @Inject
    lateinit var selectMobileServiceType: SelectMobileServiceType

    private var _binding: FragmentApplicationAboutBinding? = null
    private val binding get() = _binding!!
    private var billingHelper: BillingHelper? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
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

        billingHelper?.onActivityResult(requestCode, data)

        if (requestCode == 6666) {
            if (data == null) {
                setCurrentStatus(false, requireContext())
                return
            }
            val purchaseResultInfo = Iap.getIapClient(requireContext()).parsePurchaseResultInfoFromIntent(data)
            when (purchaseResultInfo.returnCode) {
//                OrderStatusCode.ORDER_STATE_CANCEL -> {
//                }
//                OrderStatusCode.ORDER_STATE_FAILED -> {
//                }
                OrderStatusCode.ORDER_PRODUCT_OWNED -> setCurrentStatus(true, requireContext())
                OrderStatusCode.ORDER_STATE_SUCCESS -> {
                    // pay success.
                    setCurrentStatus(true, requireContext())
//                    val inAppPurchaseData = purchaseResultInfo.inAppPurchaseData
//                    val inAppPurchaseDataSignature = purchaseResultInfo.inAppDataSignature
                }
                else -> setCurrentStatus(false, requireContext())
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
            putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
            putExtra(Intent.EXTRA_SUBJECT, String.format("#MoneyWallet %s support request", BuildConfig.VERSION_NAME))
            putExtra(Intent.EXTRA_TEXT, String.format(Locale.getDefault(), "App %s\nAndroid %s SDK%d\n%s, %s", BuildConfig.VERSION_NAME, Build.VERSION.RELEASE, Build.VERSION.SDK_INT, Build.MANUFACTURER, Build.MODEL))
        }
        startActivity(Intent.createChooser(emailIntent, "Send email..."))
    }

    private fun checkVersionStatus() {
        when (PreferencesHelper.proVersionStatus(requireContext())) {
            PreferencesHelper.PurchaseStatus.Unknown -> createBillingClient(false)
            PreferencesHelper.PurchaseStatus.Purchased -> {
                payComplete(true)
                binding.purchaseStatus.setText(R.string.prefs_about_purchase_status_true)
            }
            else -> {
                payComplete(false)
            }
        }
    }

    private fun createBillingClient(purchase: Boolean) {
        billingHelper = BillingHelper(requireActivity(), selectMobileServiceType).apply {
            setOnPurchaseListener { purchased: Boolean ->
                setCurrentStatus(purchased, context)
                billingHelper = null
            }
            if (purchase)
                purchaseProVersion()
            else
                checkPurchase()
        }
    }

    private fun setCurrentStatus(purchased: Boolean, context: Context?) {
        if (context == null)
            return

        payComplete(purchased)
        PreferencesHelper.fulfillProVersion(context, purchased)
    }

    private fun payComplete(completed: Boolean) {
        if (_binding == null)
            return
        binding.purchaseStatus.setText(if (completed) R.string.prefs_about_purchase_status_true else R.string.prefs_about_purchase_status_false)
        context?.let {
            binding.purchaseStatus.setTextColor(
                    if (completed)
                        android.R.attr.textColor
                    else
                        ContextCompat.getColor(it, R.color.colorPrimary)
            )
        }
        if (completed) binding.purchaseStatus.setOnClickListener(null) else binding.purchaseStatus.setOnClickListener { createBillingClient(true) }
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
