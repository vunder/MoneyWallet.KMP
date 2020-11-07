package ru.alexeystarchikov.moneywallet.Preferences

import android.content.Context
import android.util.AttributeSet
import androidx.preference.DialogPreference
import ru.alexeystarchikov.moneywallet.R

class SharedDataSubscribersPreference(context: Context?, attrs: AttributeSet?) : DialogPreference(context, attrs) {
    override fun getDialogLayoutResource(): Int = R.layout.dialog_pref_shared_data

    var value: String?
        get() = getPersistedString("")
        set(value) {
            persistString(value)
        }
}
