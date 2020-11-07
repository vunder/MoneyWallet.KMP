package ru.alexeystarchikov.moneywallet.Preferences

import android.content.Context
import android.util.AttributeSet
import androidx.preference.DialogPreference
import ru.alexeystarchikov.moneywallet.R

class DatabaseResetPreference(context: Context?, attrs: AttributeSet?) : DialogPreference(context, attrs) {
    override fun getDialogLayoutResource(): Int = R.layout.dialog_pref_clear_database

    var value: String?
        get() = getPersistedString(null)
        set(value) {
            persistString(value)
        }
}
