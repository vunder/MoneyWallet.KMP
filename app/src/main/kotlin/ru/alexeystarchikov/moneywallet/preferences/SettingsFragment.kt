package ru.alexeystarchikov.moneywallet.preferences

import android.annotation.SuppressLint
import android.content.DialogInterface
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import javax.inject.Inject

class SettingsFragment : PreferenceFragmentCompat() {
    @Inject
    lateinit var selectMobileServiceType: SelectMobileServiceType

    private var billingHelper: BillingHelper? = null

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        (requireActivity().application as App).appComponent.inject(this)
        setPreferencesFromResource(R.xml.app_preferences, rootKey)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
            findPreference<Preference>("shortcuts_key")?.isVisible = false
        }
        //Do not add "purchase" is case there is no info in options
        //It means that purchase history processing failed in the main activity
        val purchased = PreferencesHelper.proVersionStatus(requireContext())
        if (purchased != PreferencesHelper.PurchaseStatus.Purchased) {
            addPreferencesFromResource(R.xml.app_purchase)
            if (purchased == PreferencesHelper.PurchaseStatus.Unknown) {
                createBillingClient(false)
            }
        }
    }

    @SuppressLint("RestrictedApi")
    override fun onResume() {
        super.onResume()
        activity?.setTitle(R.string.prefs_activity_title)

        val extras = activity?.intent?.extras
        if (extras?.containsKey("navigateTo") == true) {
            val destination = extras.getString("navigateTo", "")
            // Removing navigation key
            activity?.intent?.removeExtra("navigateTo")
            lifecycleScope.launch {
                delay(200)
                findPreference<Preference>(destination)?.performClick()
            }
        }
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        if (preference.title === getString(R.string.prefs_purchase)) {
            if (PreferencesHelper.isProVersion(requireContext())) {
                Snackbar.make(requireView(), "Already bought this", Snackbar.LENGTH_LONG).show()
            } else {
                createBillingClient(true)
                return true
            }
        } else if (preference.title === getString(R.string.prefs_shared_data)) {
            if (!PreferencesHelper.isProVersion(requireContext())) {
                AlertDialog.Builder(requireContext())
                        .setMessage(R.string.prefs_purchase_unlock_shared_data)
                        .setTitle(R.string.prefs_purchase_unlock_title)
                        .setPositiveButton(R.string.dialog_purchase) { _: DialogInterface?, _: Int -> createBillingClient(true) }
                        .setNegativeButton(R.string.dialog_no, null)
                        .show()
                return true
            }
        }
        return super.onPreferenceTreeClick(preference)
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        billingHelper?.onActivityResult(requestCode, data)
    }

    private fun createBillingClient(purchase: Boolean) {
        findPreference<Preference>("purchase_pro_version")?.isEnabled = false
        billingHelper = BillingHelper(requireActivity(), selectMobileServiceType).apply {
            setOnPurchaseListener { purchased: Boolean ->
                context?.let { PreferencesHelper.fulfillProVersion(it, purchased) }
                findPreference<Preference>("purchase_pro_version")?.isVisible = !purchased
                findPreference<Preference>("purchase_pro_version")?.isEnabled = true
                billingHelper = null
            }
            if (purchase)
                purchaseProVersion()
            else
                checkPurchase()
        }
    }
}
