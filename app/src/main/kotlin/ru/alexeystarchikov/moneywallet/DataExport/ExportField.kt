package ru.alexeystarchikov.moneywallet.DataExport

import android.content.Context
import androidx.preference.PreferenceManager
import ru.alexeystarchikov.moneywallet.helpers.MapHelper.pack
import ru.alexeystarchikov.moneywallet.helpers.MapHelper.unpack
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.util.*

enum class ExportField {
    Account, Date, Number, Category, Receiver, Project, Amount, Confirmation, Notes, Tags, Location;

    companion object {
        fun getFieldsOrder(context: Context): MutableMap<ExportField, Boolean> {
            val map: MutableMap<ExportField, Boolean> = LinkedHashMap()
            val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
            val order = sharedPreferences.getString(PreferencesHelper.EXPORT_FIELDS_ORDER, "")
            if (!order.isNullOrBlank()) {
                val stringMap = unpack(order)
                for (key in stringMap.keys) {
                    map[valueOf(key)] = java.lang.Boolean.parseBoolean(stringMap[key])
                }
                for (field in values()) {
                    if (!map.containsKey(field)) map[field] = false
                }
            } else {
                for (field in values()) {
                    map[field] = true
                }
            }
            return map
        }

        fun setFieldsOrder(context: Context, order: Map<ExportField, Boolean>) {
            val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
            sharedPreferences
                    .edit()
                    .putString(PreferencesHelper.EXPORT_FIELDS_ORDER, pack(order))
                    .apply()
        }
    }
}
