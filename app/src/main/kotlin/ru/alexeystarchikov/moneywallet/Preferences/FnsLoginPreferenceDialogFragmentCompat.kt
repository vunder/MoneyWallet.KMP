package ru.alexeystarchikov.moneywallet.Preferences

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.preference.PreferenceDialogFragmentCompat
import com.google.android.material.textfield.TextInputEditText
import io.reactivex.rxjava3.core.Observable
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView
import ru.alexeystarchikov.moneywallet.Services.ReceiptInfoService
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper

class FnsLoginPreferenceDialogFragmentCompat : PreferenceDialogFragmentCompat() {
    private var login: String = ""
    private var password: String = ""

    override fun onBindDialogView(view: View) {
        super.onBindDialogView(view)
        if (context == null) return
        login = PreferencesHelper.getFnsLogin(context)
        password = PreferencesHelper.getFnsPassword(context)
        val loginEdit = view.findViewById<TextInputEditText>(R.id.login)
        val passwordEdit = view.findViewById<TextInputEditText>(R.id.password)
        loginEdit.setText(login)
        passwordEdit.setText(password)
        Observable.combineLatest(
                RxTextView.textChanges(loginEdit).startWith(login),
                RxTextView.textChanges(passwordEdit).startWith(password)
        ) { a, b -> Pair(a, b) }
                .doOnNext { x ->
                    login = x.first
                    password = x.second
                    (dialog as? AlertDialog)?.let { d ->
                        d.getButton(DialogInterface.BUTTON_POSITIVE)?.isEnabled = !login.isBlank() && !password.isBlank()
                    }
                }
                .subscribe()
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.setOnShowListener {
            val okButton = (dialog as AlertDialog).getButton(DialogInterface.BUTTON_POSITIVE)
            okButton.isEnabled = !login.isBlank() && !password.isBlank()
            okButton.setOnClickListener {
                val svc = ReceiptInfoService()
                svc.login(login, password)
                        .onErrorReturn { "" }
                        .doOnSuccess { x ->
                            if (!x.isNullOrBlank()) {
                                this.onDialogClosed(true)
                                this.dismiss()
                            } else {
                                AlertDialog.Builder(requireContext())
                                        .setTitle("ЛК ФНС")
                                        .setMessage("Ошибка входа в сервис")
                                        .setPositiveButton(R.string.dialog_ok, null)
                                        .show()
                            }
                        }
                        .subscribe()
            }
        }
        return dialog
    }

    override fun onDialogClosed(positiveResult: Boolean) {
        if (positiveResult) {
            PreferencesHelper.setFnsLogin(context, login)
            PreferencesHelper.setFnsPassword(context, password)
        } else if (preference.sharedPreferences.getString(PreferencesHelper.FNS_LK_LOGIN, "").isNullOrBlank() || preference.sharedPreferences.getString(PreferencesHelper.FNS_LK_PASSWORD, "").isNullOrBlank()) {
            preference.sharedPreferences.edit().putBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, false).apply()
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
