package ru.alexeystarchikov.moneywallet.preferences

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceDialogFragmentCompat
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.services.ReceiptInfoService
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import java.lang.StringBuilder

class FnsLoginPreferenceDialogFragmentCompat : PreferenceDialogFragmentCompat() {
    private var login: String = ""
    private var password: String = ""

    override fun onBindDialogView(view: View) {
        super.onBindDialogView(view)

        if (context == null) return
        login = PreferencesHelper.getFnsLogin(requireContext())
        password = PreferencesHelper.getFnsPassword(requireContext())
        val loginEdit = view.findViewById<TextInputEditText>(R.id.login)
        val passwordEdit = view.findViewById<TextInputEditText>(R.id.password)
        loginEdit.setText(login)
        passwordEdit.setText(password)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    merge(flowOf(login), loginEdit.textChangesFlow()),
                    merge(flowOf(password), passwordEdit.textChangesFlow())
                ) { a, b -> Pair(a, b) }
                    .collectLatest { x ->
                        login = x.first
                        password = x.second
                        (dialog as? AlertDialog)?.let { d ->
                            d.getButton(DialogInterface.BUTTON_POSITIVE)?.isEnabled =
                                login.isNotBlank() && password.isNotBlank()
                        }
                    }
            }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.setOnShowListener {
            val okButton = (dialog as AlertDialog).getButton(DialogInterface.BUTTON_POSITIVE)
            okButton.isEnabled = login.isNotBlank() && password.isNotBlank()
            okButton.setOnClickListener {
                lifecycleScope.launch(Dispatchers.IO) {
                    val loginResult = ReceiptInfoService().login(login, password)
                    withContext(Dispatchers.Main) {
                        if (loginResult is ReceiptInfoService.NetworkResult.Error) {
                            val messageBuilder = StringBuilder(100)
                                .appendLine("Ошибка входа в сервис")
                                .append(loginResult.getMessage(this@FnsLoginPreferenceDialogFragmentCompat.requireContext()))
                            AlertDialog.Builder(requireContext())
                                .setTitle("ЛК ФНС")
                                .setMessage(messageBuilder.toString())
                                .setPositiveButton(R.string.dialog_ok, null)
                                .show()
                        } else {
                            this@FnsLoginPreferenceDialogFragmentCompat.onDialogClosed(true)
                            this@FnsLoginPreferenceDialogFragmentCompat.dismiss()
                        }
                    }
                }
            }
        }
        return dialog
    }

    override fun onDialogClosed(positiveResult: Boolean) {
        if (positiveResult) {
            PreferencesHelper.setFnsLogin(requireContext(), login)
            PreferencesHelper.setFnsPassword(requireContext(), password)
        } else if (preference.sharedPreferences?.getString(PreferencesHelper.FNS_LK_LOGIN, "")
                .isNullOrBlank() || preference.sharedPreferences?.getString(
                PreferencesHelper.FNS_LK_PASSWORD,
                ""
            ).isNullOrBlank()
        ) {
            preference.sharedPreferences?.edit()
                ?.putBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, false)
                ?.apply()
        }
    }

    companion object {
        fun newInstance(key: String?): FnsLoginPreferenceDialogFragmentCompat {
            val fragment = FnsLoginPreferenceDialogFragmentCompat()
            val b = Bundle(1)
            b.putString(ARG_KEY, key)
            fragment.arguments = b
            return fragment
        }
    }
}
