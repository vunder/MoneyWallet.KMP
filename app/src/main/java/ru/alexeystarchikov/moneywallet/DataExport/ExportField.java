package ru.alexeystarchikov.moneywallet.DataExport;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import java.util.LinkedHashMap;
import java.util.Map;

import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.MapHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public enum ExportField {
    Account,
    Date,
    Number,
    Category,
    Receiver,
    Project,
    Amount,
    Confirmation,
    Notes,
    Tags,
    Location;

    public static Map<ExportField, Boolean> getFieldsOrder(Context context) {
        Map<ExportField, Boolean> map = new LinkedHashMap<>();
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        String order = sharedPreferences.getString(PreferencesHelper.EXPORT_FIELDS_ORDER, "");
        if (!StringUtils.isEmpty(order)) {
            Map<String, String> stringMap = MapHelper.unpack(order);
            for (String key : stringMap.keySet()) {
                map.put(ExportField.valueOf(key), Boolean.parseBoolean(stringMap.get(key)));
            }
            for (ExportField field : ExportField.values()) {
                if (!map.containsKey(field))
                    map.put(field, false);
            }
        } else {
            for (ExportField field : ExportField.values()) {
                map.put(field, true);
            }
        }
        return map;
    }

    public static void setFieldsOrder(Context context, Map<ExportField, Boolean> order) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        sharedPreferences
                .edit()
                .putString(PreferencesHelper.EXPORT_FIELDS_ORDER, MapHelper.pack(order))
                .apply();
    }
}
