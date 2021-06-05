package ru.alexeystarchikov.moneywallet.preferences

import android.content.Context
import android.util.AttributeSet
import androidx.preference.DialogPreference
import ru.alexeystarchikov.moneywallet.R

class DatabaseExcelExportPreference(context: Context, attrs: AttributeSet) : DialogPreference(context, attrs) {
    override fun getDialogLayoutResource(): Int {
        return R.layout.dialog_pref_export_excel
    }
}
