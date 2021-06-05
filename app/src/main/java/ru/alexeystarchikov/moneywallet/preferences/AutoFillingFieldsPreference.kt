package ru.alexeystarchikov.moneywallet.preferences

import android.content.Context
import android.util.AttributeSet
import androidx.preference.DialogPreference
import ru.alexeystarchikov.moneywallet.R

class AutoFillingFieldsPreference(context: Context, attrs: AttributeSet) : DialogPreference(context, attrs) {
    override fun getDialogLayoutResource(): Int = R.layout.dialog_pref_auto_filling_fields

    var value: String?
        get() = getPersistedString(null)
        set(value) {
            persistString(value)
        }
}
