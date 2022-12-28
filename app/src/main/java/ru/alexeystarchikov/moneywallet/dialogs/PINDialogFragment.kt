package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.text.method.PasswordTransformationMethod
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricPrompt.PromptInfo
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.DialogPinBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper

class PINDialogFragment : DialogFragment(), View.OnFocusChangeListener, View.OnKeyListener,
    TextWatcher {
    private var _binding: DialogPinBinding? = null
    private val binding get() = _binding!!
    private var pinListener: ((String?) -> Unit)? = null
    private var pinResultListener: ((Boolean) -> Unit)? = null
    private var skipDismissLogic = false
    private var newPin: String? = null
    private var pinVerified = false
    private var biometricPrompt: BiometricPrompt? = null

    private fun showSoftKeyboard(editText: EditText?) {
        if (editText == null) return
        val imm =
            requireContext().getSystemService(android.app.Service.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(editText, 0)
    }

    private fun hideSoftKeyboard(editText: EditText?) {
        if (editText == null) return
        val imm: InputMethodManager =
            requireContext().getSystemService(android.app.Service.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(editText.windowToken, 0)
    }

    private fun setFocus(editText: EditText?) {
        if (editText == null) return
        editText.isFocusable = true
        editText.isFocusableInTouchMode = true
        editText.requestFocus()
    }

    override fun afterTextChanged(s: Editable?) {}

    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

    override fun onFocusChange(v: View, hasFocus: Boolean) {
        if (hasFocus && v != binding.pinHiddenEdittext) {
            setFocus(binding.pinHiddenEdittext)
            showSoftKeyboard(binding.pinHiddenEdittext)
        }
    }

    override fun onKey(v: View, keyCode: Int, event: KeyEvent): Boolean {
        if (!(keyCode in (KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9) ||
                    keyCode in (KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9) ||
                    keyCode == KeyEvent.KEYCODE_DEL ||
                    keyCode == KeyEvent.KEYCODE_BACK)
        )
            return true

        if (event.action == KeyEvent.ACTION_DOWN && v.id == R.id.pin_hidden_edittext && keyCode == KeyEvent.KEYCODE_DEL) {
            when (binding.pinHiddenEdittext.text.length) {
                4 -> binding.pinForth.setText("")
                3 -> binding.pinThird.setText("")
                2 -> binding.pinSecond.setText("")
                1 -> binding.pinFirst.setText("")
            }
            if (binding.pinHiddenEdittext.length() > 0) binding.pinHiddenEdittext.setText(
                binding.pinHiddenEdittext.text.subSequence(
                    0,
                    binding.pinHiddenEdittext.length() - 1
                )
            )
            return true
        }

        return false
    }

    override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
        setDefaultPinBackground(binding.pinFirst)
        setDefaultPinBackground(binding.pinSecond)
        setDefaultPinBackground(binding.pinThird)
        setDefaultPinBackground(binding.pinForth)
        when (s.length) {
            0 -> {
                setFocusedPinBackground(binding.pinFirst)
                binding.pinFirst.setText("")
                binding.pinSecond.setText("")
                binding.pinThird.setText("")
                binding.pinForth.setText("")
            }
            1 -> {
                setFocusedPinBackground(binding.pinSecond)
                binding.pinFirst.setText(s[0].toString())
                binding.pinSecond.setText("")
                binding.pinThird.setText("")
                binding.pinForth.setText("")
            }
            2 -> {
                setFocusedPinBackground(binding.pinThird)
                binding.pinSecond.setText(s[1].toString())
                binding.pinThird.setText("")
                binding.pinForth.setText("")
            }
            3 -> {
                setFocusedPinBackground(binding.pinForth)
                binding.pinThird.setText(s[2].toString())
                binding.pinForth.setText("")
            }
            4 -> {
                setDefaultPinBackground(binding.pinForth)
                binding.pinForth.setText(s[3].toString())
                hideSoftKeyboard(binding.pinForth)
                onDataEntered(s.toString())
            }
        }
    }

    private fun setDefaultPinBackground(editText: EditText) {
        setViewBackground(
            editText,
            ContextCompat.getDrawable(requireContext(), R.drawable.pin_background)
        )
    }

    private fun setFocusedPinBackground(editText: EditText) {
        setViewBackground(
            editText,
            ContextCompat.getDrawable(requireContext(), R.drawable.pin_focused_background)
        )
    }

    private fun setViewBackground(view: View?, background: Drawable?) {
        if (view == null || background == null) return
        view.background = background
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        isCancelable = arguments?.getBoolean(CAN_DISMISS) ?: false
        _binding = DialogPinBinding.inflate(inflater, container, false)

        binding.pinHiddenEdittext.addTextChangedListener(this)

        binding.pinFirst.onFocusChangeListener = this
        binding.pinSecond.onFocusChangeListener = this
        binding.pinThird.onFocusChangeListener = this
        binding.pinForth.onFocusChangeListener = this

        binding.pinFirst.setOnKeyListener(this)
        binding.pinSecond.setOnKeyListener(this)
        binding.pinThird.setOnKeyListener(this)
        binding.pinForth.setOnKeyListener(this)
        binding.pinHiddenEdittext.setOnKeyListener(this)

        val passwordTransformationMethod = MyPasswordTransformationMethod()
        binding.pinFirst.transformationMethod = passwordTransformationMethod
        binding.pinSecond.transformationMethod = passwordTransformationMethod
        binding.pinThird.transformationMethod = passwordTransformationMethod
        binding.pinForth.transformationMethod = passwordTransformationMethod

        val isAskPin = arguments?.getBoolean(ASK_PIN) == true
        val isChangePin = arguments?.getBoolean(CHANGE_PIN) == true
        val isNewPin = arguments?.getBoolean(NEW_PIN) == true
        if (PreferenceManager.getDefaultSharedPreferences(requireContext())
                .getBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false)
            && (arguments?.getBoolean(ASK_PIN) == true)
        ) {
            val biometricManager = BiometricManager.from(requireContext())
            if (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS) {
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
            _binding?.pinHiddenEdittext?.setText("")

            val biometrics = arguments?.getBoolean(BIOMETRICS) == true
            if (biometrics) {
                showBiometrics()
            } else {
                showKeyboard()
            }
        }
        return dialog
    }

    override fun getTheme(): Int {
        return R.style.FullScreenDialogTheme
    }

    private fun onDataEntered(enteredPin: String) {
        if (arguments == null) {
            skipDismissLogic = true
            dismiss()
            return
        }
        val currentPin = arguments?.getString(PIN)
        val isAskPin = arguments?.getBoolean(ASK_PIN) == true
        val isChangePin = arguments?.getBoolean(CHANGE_PIN) == true
        val isNewPin = arguments?.getBoolean(NEW_PIN) == true
        if (isAskPin) {
            if (enteredPin == currentPin) {
                pinResultListener?.invoke(true)
            } else {
                showKeyboard()
                Toast.makeText(context, R.string.prefs_security_incorrect_pin, Toast.LENGTH_LONG)
                    .show()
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
                    Toast.makeText(
                        context,
                        R.string.prefs_security_pins_not_equal,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        } else if (isChangePin) {
            if (!pinVerified) {
                if (enteredPin == currentPin) {
                    pinVerified = true
                    binding.message.setText(R.string.prefs_security_enter_new_pin)
                } else {
                    Toast.makeText(
                        context,
                        R.string.prefs_security_incorrect_pin,
                        Toast.LENGTH_LONG
                    ).show()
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
                        Toast.makeText(
                            context,
                            R.string.prefs_security_pins_not_equal,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
        binding.pinHiddenEdittext.setText("")
        if (isNewPin || isChangePin)
            showSoftKeyboard(binding.pinHiddenEdittext)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun showBiometrics() {
        if (activity == null) return
        binding.image.visibility = View.GONE
        /*if (binding.pinEntryView.value.isNotEmpty()) binding.pinEntryView.clearValue()
        binding.pinEntryView.clearFocus()*/
        val executor = ContextCompat.getMainExecutor(requireContext())
        biometricPrompt =
            BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    biometricPrompt = null
                    pinResultListener?.invoke(true)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode == BiometricPrompt.ERROR_CANCELED || errorCode == BiometricPrompt.ERROR_USER_CANCELED || errorCode == BiometricPrompt.ERROR_LOCKOUT || errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                        biometricPrompt = null
                        /*_binding?.pinEntryView?.requestPinEntryFocus()*/
                        showSoftKeyboard(_binding?.pinHiddenEdittext)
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

    private fun showKeyboard() {
        lifecycleScope.launch {
            delay(100)
            _binding?.pinFirst?.requestFocus()
        }
    }

    class MyPasswordTransformationMethod : PasswordTransformationMethod() {
        override fun getTransformation(source: CharSequence, view: View): CharSequence {
            return PasswordCharSequence(source)
        }

        private inner class PasswordCharSequence(private val mSource: CharSequence) : CharSequence {

            override val length: Int
                get() = mSource.length

            override fun get(index: Int): Char {
                return '\u2b24'
            }

            override fun subSequence(startIndex: Int, endIndex: Int): CharSequence {
                return mSource.subSequence(startIndex, endIndex) // Return default
            }
        }
    }

    companion object {
        fun newPin(canDismiss: Boolean, fragmentManager: FragmentManager) = channelFlow {
            val fragment = PINDialogFragment()
            fragment.pinListener = { pin: String? ->
                if (pin != null || !fragment.skipDismissLogic)
                    fragment.dismiss()
                fragment.lifecycleScope.launch {
                    this@channelFlow.send(pin)
                    this@channelFlow.close()
                }
            }
            val args = Bundle()
            args.putBoolean(NEW_PIN, true)
            args.putBoolean(CAN_DISMISS, canDismiss)
            fragment.arguments = args
            fragmentManager.beginTransaction().add(fragment, "NewPIN").commitNowAllowingStateLoss()
            awaitClose()
        }

        fun askPin(
            pin: String,
            canDismiss: Boolean,
            biometrics: Boolean,
            fragmentManager: FragmentManager
        ) = channelFlow {
            val fragment = PINDialogFragment()
            fragment.pinResultListener = { success: Boolean ->
                fragment.skipDismissLogic = true
                fragment.dismiss()
                fragment.lifecycleScope.launch {
                    this@channelFlow.send(success)
                    this@channelFlow.close()
                }
            }
            val args = Bundle()
            args.putBoolean(ASK_PIN, true)
            args.putBoolean(BIOMETRICS, biometrics)
            args.putString(PIN, pin)
            args.putBoolean(CAN_DISMISS, canDismiss)
            fragment.arguments = args
            fragmentManager.beginTransaction().add(fragment, "AskPIN")
                .commitNowAllowingStateLoss()
            awaitClose()
        }

        fun changePin(pin: String?, fragmentManager: FragmentManager) = channelFlow {
            val fragment = PINDialogFragment()
            fragment.pinListener = { pin: String? ->
                if (pin != null || !fragment.skipDismissLogic)
                    fragment.dismiss()
                fragment.lifecycleScope.launch {
                    this@channelFlow.send(pin)
                    this@channelFlow.close()
                }
            }
            val args = Bundle()
            args.putBoolean(CHANGE_PIN, true)
            args.putString(PIN, pin)
            args.putBoolean(CAN_DISMISS, true)
            fragment.arguments = args
            fragmentManager.beginTransaction().add(fragment, "ChangesPIN")
                .commitNowAllowingStateLoss()
            awaitClose()
        }

        private const val NEW_PIN = "NEW_PIN"
        private const val ASK_PIN = "ASK_PIN"
        private const val BIOMETRICS = "BIOMETRICS"
        private const val CHANGE_PIN = "CHANGE_PIN"
        private const val PIN = "PIN"
        private const val CAN_DISMISS = "CAN_DISMISS"
    }
}
