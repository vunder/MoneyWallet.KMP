package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentApplicationAboutBinding
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class AppAboutFragment : FragmentBase() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    private var _binding: FragmentApplicationAboutBinding? = null
    private val binding get() = _binding!!
    private var billingHelper: BillingHelper? = null
    private var _proVersionPayload = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentApplicationAboutBinding.inflate(inflater, container, false)
        return binding.root
    }

    fun onNewIntent(intent: Intent?) {
        billingHelper?.onNewIntent(intent)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (Locale.getDefault().language != "ru") {
            binding.vkImage.visibility = View.GONE
        } else {
            binding.fbImage.visibility = View.GONE
        }
        binding.iconsValue.setOnClickListener { iconsAuthorClick() }
        binding.vkImage.setOnClickListener { vkClick() }
        binding.fbImage.setOnClickListener { fbClick() }
        binding.email.setOnClickListener { sendEmailClick() }
        binding.restorePurchasesButton.setOnClickListener { createBillingClient(false) }
        checkVersionStatus()
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        billingHelper?.onActivityResult(requestCode, data)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun iconsAuthorClick() {
//        val browserIntent =
//            Intent(Intent.ACTION_VIEW, Uri.parse("mailto:spider3220@outlook.com"))
//        startActivity(browserIntent)
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf("spider3220@outlook.com"))
        }
        startActivity(Intent.createChooser(emailIntent, "Send email..."))
    }

    private fun vkClick() {
        val browserIntent =
            Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.prefs_app_web_site_vk)))
        startActivity(browserIntent)
    }

    private fun fbClick() {
        val browserIntent =
            Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.prefs_app_web_site_fb)))
        startActivity(browserIntent)
    }

    private fun sendEmailClick() {
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            val subject = String.format("#MoneyWallet %s support request", BuildConfig.VERSION_NAME)
            val body = buildString(500) {
                appendLine("App ${BuildConfig.VERSION_NAME}")
                appendLine("Android ${Build.VERSION.RELEASE} SDK${Build.VERSION.SDK_INT}")
                append("${Build.MANUFACTURER}, ${Build.MODEL} Platform ${BuildConfig.FLAVOR} ")
                    .append("Flavor=").appendLine(BuildConfig.FLAVOR)
                appendLine(if (PreferencesHelper.isProVersion(requireContext())) "Pro" else "(NoPro)")
                appendLine("DB_VERSION=$DB_VERSION")
                database.openHelper.readableDatabase.query("SELECT Date, VersionMajor, VersionMinor, AndroidVersion  FROM Version ORDER BY VersionMajor DESC, VersionMinor DESC, AndroidVersion DESC")
                    .use { cursor ->
                        if (cursor.moveToNext()) {
                                append("Last DB update: ")
                                append("Date=").append(cursor.getString(0)).append(", ")
                                append("VersionMajor=").append(cursor.getInt(1)).append(", ")
                                append("VersionMinor=").append(cursor.getInt(2)).append(", ")
                                append("AndroidVersion=").appendLine(cursor.getInt(3))
                        }
                    }
                if (_proVersionPayload.isNotBlank())
                    append("Purchase: ").appendLine(_proVersionPayload)
            }

            data = Uri.parse("mailto:")

            putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        startActivity(Intent.createChooser(emailIntent, "Send email..."))
    }

    private fun checkVersionStatus() {
        PreferencesHelper.proVersionStatus(requireContext()).let { status ->
            if (status == PreferencesHelper.PurchaseStatus.Unknown)
                createBillingClient(false)
            else
                payComplete(status == PreferencesHelper.PurchaseStatus.Purchased)
        }
    }

    private fun createBillingClient(purchase: Boolean) {
        billingHelper = BillingHelper(requireActivity()).apply {
            setOnPurchaseListener { purchased, payload ->
                _proVersionPayload = payload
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

        lifecycleScope.launch(Dispatchers.Main) {
            payComplete(purchased)
            PreferencesHelper.fulfillProVersion(context, purchased)
        }
    }

    private fun payComplete(completed: Boolean) {
        if (_binding == null)
            return
        binding.purchaseStatus.setText(if (completed) R.string.prefs_about_purchase_status_true else R.string.prefs_about_purchase_status_false)
        context?.let {
            binding.purchaseStatus.setTextColor(
                if (completed) {
                    val typedValue = TypedValue()
                    it.theme.resolveAttribute(android.R.attr.colorForeground, typedValue, true)
                    typedValue.data
                } else
                    ContextCompat.getColor(it, R.color.colorPrimary)
            )
        }
        if (completed) binding.purchaseStatus.setOnClickListener(null) else binding.purchaseStatus.setOnClickListener {
            createBillingClient(
                true
            )
        }
//        _binding?.restorePurchasesButton?.visibility = if (completed) View.GONE else View.VISIBLE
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
