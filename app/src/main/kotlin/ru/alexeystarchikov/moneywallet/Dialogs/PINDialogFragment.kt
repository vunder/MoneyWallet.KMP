package ru.alexeystarchikov.moneywallet.Dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricPrompt.PromptInfo
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.preference.PreferenceManager
import com.goodiebag.pinview.Pinview
import com.goodiebag.pinview.Pinview.PinViewEventListener
import io.reactivex.Single
import io.reactivex.SingleEmitter
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.DialogPinBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper

class PINDialogFragment : DialogFragment(), PinViewEventListener {
    private var _binding: DialogPinBinding? = null
    private val binding get() = _binding!!
    private var pinListener: ((String?) -> Unit)? = null
    private var pinResultListener: ((Boolean) -> Unit)? = null
    private var skipDismissLogic = false
    private var newPin: String? = null
    private var pinVerified = false
    private var biometricPrompt: BiometricPrompt? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        isCancelable = arguments?.getBoolean(CAN_DISMISS) ?: false
        _binding = DialogPinBinding.inflate(inflater, container, false)
        binding.pinEntryView.setPinViewEventListener(this)
        val isAskPin = arguments?.getBoolean(ASK_PIN) == true
        val isChangePin = arguments?.getBoolean(CHANGE_PIN) == true
        val isNewPin = arguments?.getBoolean(NEW_PIN) == true
        if (context != null && PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false)
                && (arguments?.getBoolean(ASK_PIN) == true)) {
            val biometricManager = BiometricManager.from(requireContext())
            if (biometricManager.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS) {
                binding.image.setOnClickListener { showBiometrics() }
            }
        }
        if (isAskPin || isChangePin)
            binding.message.setText(R.string.prefs_security_enter_pin)
        else if (isNewPin)
            binding.message.setText(R.string.prefs_security_enter_new_pin)
        if (savedInstanceState != null) {
            skipDismissLogic = true
            dismiss()
        }
        return binding.root
    }

    override fun onDismiss(dialog: DialogInterface) {
        if (!skipDismissLogic && arguments?.getBoolean(CAN_DISMISS) == true) {
            skipDismissLogic = true
            pinListener?.invoke(null)
            pinResultListener?.invoke(false)
        }
        biometricPrompt?.cancelAuthentication()
        biometricPrompt = null
        super.onDismiss(dialog)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.setOnShowListener {
            val biometrics = arguments?.getBoolean(BIOMETRICS) == true
            if (biometrics) {
                showBiometrics()
            } else {
                _binding?.pinEntryView?.requestPinEntryFocus()
            }
        }
        return dialog
    }

    override fun getTheme(): Int {
        return R.style.FullScreenDialogTheme
    }

    override fun onDataEntered(pinview: Pinview, fromUser: Boolean) {
        if (arguments == null) {
            skipDismissLogic = true
            dismiss()
            return
        }
        val enteredPin = pinview.value
        val currentPin = arguments?.getSerializable(PIN)
        val isAskPin = arguments?.getBoolean(ASK_PIN) == true
        val isChangePin = arguments?.getBoolean(CHANGE_PIN) == true
        val isNewPin = arguments?.getBoolean(NEW_PIN) == true
        if (isAskPin) {
            if (enteredPin == currentPin) {
                pinResultListener?.invoke(true)
            } else {
                Toast.makeText(context, R.string.prefs_security_incorrect_pin, Toast.LENGTH_LONG).show()
            }
        } else if (isNewPin) {
            when {
                newPin.isNullOrBlank() -> {
                    newPin = enteredPin
                    binding.message.setText(R.string.prefs_security_confirm_pin)
                }
                enteredPin == newPin -> {
                    skipDismissLogic = true
                    pinListener?.invoke(enteredPin)
                }
                else -> {
                    newPin = null
                    binding.message.setText(R.string.prefs_security_enter_new_pin)
                    Toast.makeText(context, R.string.prefs_security_pins_not_equal, Toast.LENGTH_LONG).show()
                }
            }
        } else if (isChangePin) {
            if (!pinVerified) {
                if (enteredPin == currentPin) {
                    pinVerified = true
                    binding.message.setText(R.string.prefs_security_enter_new_pin)
                } else {
                    Toast.makeText(context, R.string.prefs_security_incorrect_pin, Toast.LENGTH_LONG).show()
                }
            } else {
                when {
                    newPin.isNullOrBlank() -> {
                        newPin = enteredPin
                        binding.message.setText(R.string.prefs_security_confirm_pin)
                    }
                    enteredPin == newPin -> {
                        skipDismissLogic = true
                        pinListener?.invoke(enteredPin)
                    }
                    else -> {
                        newPin = null
                        binding.message.setText(R.string.prefs_security_enter_new_pin)
                        Toast.makeText(context, R.string.prefs_security_pins_not_equal, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        pinview.clearValue()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun showBiometrics() {
        if (activity == null) return
        binding.image.visibility = View.GONE
        if (binding.pinEntryView.value.isNotEmpty()) binding.pinEntryView.clearValue()
        binding.pinEntryView.clearFocus()
        val executor = ContextCompat.getMainExecutor(activity)
        biometricPrompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                biometricPrompt = null
                pinResultListener?.invoke(true)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode == BiometricPrompt.ERROR_CANCELED || errorCode == BiometricPrompt.ERROR_USER_CANCELED || errorCode == BiometricPrompt.ERROR_LOCKOUT || errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                    biometricPrompt = null
                    _binding?.pinEntryView?.requestPinEntryFocus()
                    _binding?.image?.visibility = View.VISIBLE
                }
            }
        })
        val promptInfo = PromptInfo.Builder()
                .setTitle(getString(R.string.prefs_security_biometrics_prompt_title))
                .setSubtitle(getString(R.string.prefs_security_biometrics_prompt_subtitle))
                .setNegativeButtonText(getString(R.string.prefs_security_enter_pin))
                .build()
        biometricPrompt!!.authenticate(promptInfo)
    }

    companion object {
        fun newPin(canDismiss: Boolean?, fragmentManager: FragmentManager): Single<String?> {
            return Single.create { s: SingleEmitter<String?> ->
                val fragment = PINDialogFragment()
                fragment.pinListener = { pin: String? ->
                    if (pin == null) {
                        fragment.dismiss()
                        s.onError(Throwable())
                    } else {
                        fragment.dismiss()
                        s.onSuccess(pin)
                    }
                }
                val args = Bundle()
                args.putBoolean(NEW_PIN, true)
                args.putBoolean(CAN_DISMISS, canDismiss!!)
                fragment.arguments = args
                fragmentManager.beginTransaction().add(fragment, "NewPIN").commitNowAllowingStateLoss()
            }
        }

        fun askPin(pin: String?, canDismiss: Boolean?, biometrics: Boolean, fragmentManager: FragmentManager): Single<Boolean> {
            return Single.create { s: SingleEmitter<Boolean> ->
                val fragment = PINDialogFragment()
                fragment.pinResultListener = { success: Boolean ->
                    fragment.skipDismissLogic = true
                    fragment.dismiss()
                    s.onSuccess(success)
                }
                val args = Bundle()
                args.putBoolean(ASK_PIN, true)
                args.putBoolean(BIOMETRICS, biometrics)
                args.putString(PIN, pin)
                args.putBoolean(CAN_DISMISS, canDismiss!!)
                fragment.arguments = args
                fragmentManager.beginTransaction().add(fragment, "AskPIN").commitNowAllowingStateLoss()
            }
        }

        fun changePin(pin: String?, fragmentManager: FragmentManager): Single<String?> {
            return Single.create { s: SingleEmitter<String?> ->
                val fragment = PINDialogFragment()
                fragment.pinListener = { pin: String? ->
                    if (pin == null) {
                        fragment.dismiss()
                        s.onError(Throwable())
                    } else {
                        fragment.dismiss()
                        s.onSuccess(pin)
                    }
                }
                val args = Bundle()
                args.putBoolean(CHANGE_PIN, true)
                args.putString(PIN, pin)
                args.putBoolean(CAN_DISMISS, true)
                fragment.arguments = args
                fragmentManager.beginTransaction().add(fragment, "ChangesPIN").commitNowAllowingStateLoss()
            }
        }

        private const val NEW_PIN = "NEW_PIN"
        private const val ASK_PIN = "ASK_PIN"
        private const val BIOMETRICS = "BIOMETRICS"
        private const val CHANGE_PIN = "CHANGE_PIN"
        private const val PIN = "PIN"
        private const val CAN_DISMISS = "CAN_DISMISS"
    }
}
