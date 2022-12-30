package ru.alexeystarchikov.moneywallet.preferences

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.os.Bundle
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricPrompt.PromptInfo
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreference
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dialogs.PINDialogFragment
import ru.alexeystarchikov.moneywallet.Encryption.decrypt
import ru.alexeystarchikov.moneywallet.Encryption.encrypt
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper

class SecurityPreferenceFragment : PreferenceFragmentCompat(), OnSharedPreferenceChangeListener {
    private var biometricPrompt: BiometricPrompt? = null

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences_security, rootKey)
        preferenceManager.sharedPreferences?.registerOnSharedPreferenceChangeListener(this)
        val biometricManager = BiometricManager.from(requireContext())
        val sp = findPreference<SwitchPreference>(PreferencesHelper.BIOMETRICS_PROTECTION)
        if (sp != null) {
            when (val status =
                biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
                BiometricManager.BIOMETRIC_SUCCESS -> {
                    sp.isVisible = true
                    sp.setSummary(R.string.prefs_security_biometrics_description)
                }
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE, BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> {
                    sp.isVisible = false
                    sp.isChecked = false
                }
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                    sp.isVisible = true
                    sp.dependency = null
                    sp.isEnabled = false
                    sp.isChecked = false
                    sp.setSummary(R.string.prefs_security_biometrics_no_associations)
                }
                else -> {
                    error("Unknown Biometric result $status")
                }
            }
        }
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        if (activity == null) return super.onPreferenceTreeClick(preference)

        if (preference.key == "change_password") {
            val sharedPreferences = preferenceManager.sharedPreferences
            val pin =
                decrypt(sharedPreferences?.getString(PreferencesHelper.PASSWORD_PIN_VALUE, ""))
            lifecycleScope.launch {
                PINDialogFragment.changePin(pin, requireActivity().supportFragmentManager)
                    .filterNotNull().collect {
                        sharedPreferences?.edit()
                            ?.putString(PreferencesHelper.PASSWORD_PIN_VALUE, encrypt(it))?.apply()
                    }
            }
            return true
        } else if (preference.key == PreferencesHelper.BIOMETRICS_PROTECTION) {
            val sharedPreferences = preferenceManager.sharedPreferences
            val useBiometrics =
                sharedPreferences?.getBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false)
                    ?: false
            if (useBiometrics) {
                sharedPreferences?.edit()
                    ?.putBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false)?.apply()
                val executor = ContextCompat.getMainExecutor(requireContext())
                biometricPrompt = BiometricPrompt(this,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            super.onAuthenticationSucceeded(result)
                            biometricPrompt = null
                            findPreference<SwitchPreference>(PreferencesHelper.BIOMETRICS_PROTECTION)?.isChecked =
                                true
                            sharedPreferences?.edit()
                                ?.putBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, true)?.apply()
                        }

                        override fun onAuthenticationError(
                            errorCode: Int, errString: CharSequence
                        ) {
                            super.onAuthenticationError(errorCode, errString)
                            biometricPrompt = null
                            findPreference<SwitchPreference>(PreferencesHelper.BIOMETRICS_PROTECTION)?.isChecked =
                                false
                            sharedPreferences?.edit()
                                ?.putBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false)
                                ?.apply()
                        }
                    })
                val promptInfo = PromptInfo.Builder()
                    .setTitle(getString(R.string.prefs_security_biometrics_prompt_title))
                    .setSubtitle(getString(R.string.prefs_security_biometrics_prompt_subtitle))
                    .setNegativeButtonText(getString(R.string.dialog_cancel)).build()
                biometricPrompt!!.authenticate(promptInfo)
            }
            return true
        }
        return super.onPreferenceTreeClick(preference)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (activity == null || sharedPreferences == null) return

        if (key == PreferencesHelper.PASSWORD_PROTECTION) {
            val protection =
                sharedPreferences.getBoolean(PreferencesHelper.PASSWORD_PROTECTION, false)
            if (protection) {
                val preference =
                    findPreference<SwitchPreference>(PreferencesHelper.BIOMETRICS_PROTECTION)
                if (preference != null) preference.isChecked = false
                sharedPreferences.edit().putBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false)
                    .apply()
                if (!sharedPreferences.contains(PreferencesHelper.PASSWORD_PIN_VALUE)) {
                    lifecycleScope.launch {
                        PINDialogFragment.newPin(true, requireActivity().supportFragmentManager)
                            .collect {
                                if (it.isNullOrBlank()) {
                                    val sp =
                                        findPreference<SwitchPreference>(PreferencesHelper.PASSWORD_PROTECTION)
                                    if (sp != null) sp.isChecked = false
                                } else {
                                    sharedPreferences.edit().putString(
                                        PreferencesHelper.PASSWORD_PIN_VALUE, encrypt(it)
                                    ).apply()
                                }
                            }
                    }
                }
            } else {
                if (sharedPreferences.contains(PreferencesHelper.PASSWORD_PIN_VALUE)) {
                    val pin = decrypt(
                        sharedPreferences.getString(
                            PreferencesHelper.PASSWORD_PIN_VALUE, ""
                        )
                    )
                    lifecycleScope.launch {
                        PINDialogFragment.askPin(
                            pin, true, sharedPreferences.getBoolean(
                                PreferencesHelper.BIOMETRICS_PROTECTION, false
                            ), requireActivity().supportFragmentManager
                        ).collect {
                            if (it) {
                                sharedPreferences.edit()
                                    .remove(PreferencesHelper.PASSWORD_PIN_VALUE)
                                    .putBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false)
                                    .apply()
                                val preference =
                                    findPreference<SwitchPreference>(PreferencesHelper.BIOMETRICS_PROTECTION)
                                if (preference != null) preference.isChecked = false
                            } else {
                                val sp =
                                    findPreference<SwitchPreference>(PreferencesHelper.PASSWORD_PROTECTION)
                                if (sp != null) sp.isChecked = true
                            }
                        }
                    }
                }
            }
        }
    }


    override fun onDestroyView() {
        biometricPrompt?.cancelAuthentication()
        biometricPrompt = null
        super.onDestroyView()
    }

    override fun onDestroy() {
        preferenceManager.sharedPreferences?.unregisterOnSharedPreferenceChangeListener(this)
        super.onDestroy()
    }
}
