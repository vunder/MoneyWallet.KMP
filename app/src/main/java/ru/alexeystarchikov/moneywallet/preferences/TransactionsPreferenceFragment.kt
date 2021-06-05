package ru.alexeystarchikov.moneywallet.preferences

import android.annotation.SuppressLint
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.os.Bundle
import android.view.View
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.preferences.FnsLoginPreferenceDialogFragmentCompat.Companion.newInstance
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper

class TransactionsPreferenceFragment : PreferenceFragmentCompat(), OnSharedPreferenceChangeListener {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences_transactions, rootKey)

        val extras = activity?.intent?.extras
        if (extras?.containsKey("scrollTo") == true) {
            val destination = extras.getString("scrollTo", "")
            // Removing navigation key
            activity?.intent?.removeExtra("scrollTo")
            lifecycleScope.launch {
                delay(200)
                scrollToPreference(destination)
            }
        }
    }

    override fun onDisplayPreferenceDialog(preference: Preference?) {
        var dialogFragment: DialogFragment? = null
        if (preference is AutoFillingFieldsPreference) {
            // Create a new instance of TimePreferenceDialogFragment with the key of the related
            // Preference
            dialogFragment = AutoFillingFieldsPreferenceDialogFragmentCompat.newInstance(preference.getKey())
        } else if (preference is FnsLoginPreference) {
            // Create a new instance of TimePreferenceDialogFragment with the key of the related
            // Preference
            dialogFragment = newInstance(preference.getKey())
        }
        if (dialogFragment != null) {
            // The dialog was created (it was one of our custom Preferences), show the dialog for it
            dialogFragment.setTargetFragment(this, 0)
            dialogFragment.show(parentFragmentManager, "android.support.v7.preference" +
                    ".PreferenceFragment.DIALOG")
        } else {
            // Dialog creation could not be handled here. Try with the super method.
            super.onDisplayPreferenceDialog(preference)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sharedPreferences = preferenceScreen.sharedPreferences
        if (!(sharedPreferences.contains(PreferencesHelper.FNS_LK_LOGIN) || sharedPreferences.contains(PreferencesHelper.FNS_LK_PASSWORD))) {
            val preference = findPreference<SwitchPreference>(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT)
            if (preference != null) preference.isChecked = false
            scrollToPreference(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT)
            sharedPreferences.edit().putBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, false).apply()
        }
    }

    @SuppressLint("RestrictedApi")
    override fun onPreferenceTreeClick(preference: Preference?): Boolean {
        if (preference?.key == PreferencesHelper.FILL_SPLIT_FROM_RECEIPT) {
            val sharedPreferences = preferenceScreen.sharedPreferences
            sharedPreferences.unregisterOnSharedPreferenceChangeListener(this)
            sharedPreferences.registerOnSharedPreferenceChangeListener(this)
            if (sharedPreferences.getBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, false) && !(sharedPreferences.contains(PreferencesHelper.FNS_LK_LOGIN) || sharedPreferences.contains(PreferencesHelper.FNS_LK_PASSWORD))) {
                val p = findPreference<Preference>("fns_login_key")
                p?.performClick()
            }
        }
        return super.onPreferenceTreeClick(preference)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (sharedPreferences == null)
            return

        if (!(sharedPreferences.contains(PreferencesHelper.FNS_LK_LOGIN) || sharedPreferences.contains(PreferencesHelper.FNS_LK_PASSWORD))) {
            val preference = findPreference<SwitchPreference>(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT)
            if (preference != null) preference.isChecked = false
            sharedPreferences.unregisterOnSharedPreferenceChangeListener(this)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        preferenceScreen.sharedPreferences.unregisterOnSharedPreferenceChangeListener(this)
    }
}
