package ru.alexeystarchikov.moneywallet.Preferences

import android.content.DialogInterface
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper.OnPurchaseListener
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper

class SettingsFragment : PreferenceFragmentCompat() {
    private var billingHelper: BillingHelper? = null

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.app_preferences, rootKey)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
            findPreference<Preference>("shortcuts_key")?.isVisible = false
        }
        if (context != null) {
            //Do not add "purchase" is case there is no info in options
            //It means that purchase history processing failed in the main activity
            if (!PreferencesHelper.isProVersion(context)) {
                addPreferencesFromResource(R.xml.app_purchase)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        activity?.setTitle(R.string.prefs_activity_title)
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        if (preference.title === getString(R.string.prefs_purchase)) {
            if (context != null) {
                if (PreferencesHelper.isProVersion(context)) {
                    Toast.makeText(context, "Already bought this", Toast.LENGTH_SHORT).show()
                } else {
                    createBillingClient()
                    return true
                }
            }
        } else if (preference.title === getString(R.string.prefs_shared_data)) {
            if (context != null) {
                if (!PreferencesHelper.isProVersion(context)) {
                    AlertDialog.Builder(requireContext())
                            .setMessage(R.string.prefs_purchase_unlock_shared_data)
                            .setTitle(R.string.prefs_purchase_unlock_title)
                            .setPositiveButton(R.string.dialog_purchase) { _: DialogInterface?, _: Int -> createBillingClient() }
                            .setNegativeButton(R.string.dialog_no, null)
                            .show()
                    return true
                }
            }
        }
        return super.onPreferenceTreeClick(preference)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        billingHelper?.onActivityResult(requestCode, data)
    }

    private fun createBillingClient() {
        findPreference<Preference>("purchase_pro_version")?.isEnabled = false
        billingHelper = BillingHelper(requireActivity())
                .setOnPurchaseListener(object : OnPurchaseListener {
                    override fun onPurchase(purchased: Boolean) {
                        val p = findPreference<Preference>("purchase_pro_version")
                        if (purchased)
                            p?.isVisible = false
                        else
                            p?.isEnabled = true
                        billingHelper = null
                    }
                })
        billingHelper?.purchaseProVersion()
    }
}