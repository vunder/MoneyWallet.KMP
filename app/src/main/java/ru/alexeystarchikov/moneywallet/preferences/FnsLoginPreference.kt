package ru.alexeystarchikov.moneywallet.preferences

import android.content.Context
import android.util.AttributeSet
import androidx.preference.DialogPreference
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper

class FnsLoginPreference(context: Context, attrs: AttributeSet?) : DialogPreference(context, attrs) {
    override fun getDialogLayoutResource(): Int {
        return R.layout.dialog_pref_fns_login
    }

    override fun getSummary(): CharSequence {
        return if (!(sharedPreferences?.contains(PreferencesHelper.FNS_LK_LOGIN) == true || sharedPreferences?.contains(PreferencesHelper.FNS_LK_PASSWORD) == true))
            context.getString(R.string.prefs_trn_scan_receipt_fns_login_description)
        else
            ":)"
    }

    var value: String?
        get() = getPersistedString("")
        set(value) {
            persistString(value)
        }
}
