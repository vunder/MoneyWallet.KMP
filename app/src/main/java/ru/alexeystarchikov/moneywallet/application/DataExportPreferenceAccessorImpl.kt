package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.domain.DataExportPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.safeDelete
import ru.alexeystarchikov.moneywallet.models.Option
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat

class DataExportPreferenceAccessorImpl(
    context: Context
) : DataExportPreferenceAccessor {
    private val _preferences = PreferenceDataStoreFactory.create(
        migrations = listOf(
            SharedPreferencesMigration(
                produceSharedPreferences = { PreferenceManager.getDefaultSharedPreferences(context) },
                keysToMigrate = setOf(
                    EXPORT_DECIMAL_SEPARATOR.name,
                    EXPORT_GROUP_SEPARATOR.name,
                    EXPORT_DATE_FORMAT.name,
                    EXPORT_FIELDS_ORDER.name
                )
            ),
        ),
        produceFile = { context.preferencesDataStoreFile(PREFS_NAME) }
    )

    override suspend fun backup(): List<Option> {
        val data = _preferences.data.first()
        return listOfNotNull(
            data[EXPORT_DECIMAL_SEPARATOR]?.let {
                Option("application.exportdecimalseparator", it)
            },
            data[EXPORT_GROUP_SEPARATOR]?.let {
                Option("application.exportgroupseparator", it)
            },
            data[EXPORT_DATE_FORMAT]?.let {
                Option("application.exportdateformat", it)
            },
            data[EXPORT_FIELDS_ORDER]?.let {
                Option("application.fieldsorder", it)
            }
        )
    }

    override suspend fun restore(options: List<Option>) {
        _preferences.edit { data ->
            options.firstOrNull { it.name == "application.exportdecimalseparator" && !it.value.isNullOrBlank() }
                ?.let { data[EXPORT_DECIMAL_SEPARATOR] = it.value!! }
                ?: run { data.safeDelete(EXPORT_DECIMAL_SEPARATOR) }
            options.firstOrNull { it.name == "application.exportgroupseparator" && !it.value.isNullOrBlank() }
                ?.let { data[EXPORT_GROUP_SEPARATOR] = it.value!! }
                ?: run { data.safeDelete(EXPORT_GROUP_SEPARATOR) }
            options.firstOrNull { it.name == "application.exportdateformat" && !it.value.isNullOrBlank() }
                ?.let { data[EXPORT_DATE_FORMAT] = it.value!! }
                ?: run { data.safeDelete(EXPORT_DATE_FORMAT) }
            options.firstOrNull { it.name == "application.fieldsorder" && !it.value.isNullOrBlank() }
                ?.let { data[EXPORT_FIELDS_ORDER] = it.value!! }
                ?: run { data.safeDelete(EXPORT_FIELDS_ORDER) }
        }
    }

    override suspend fun setExportDecimalSeparator(value: String) {
        _preferences.edit {
            if (value.isNotBlank())
                it[EXPORT_DECIMAL_SEPARATOR] = value
            else
                it.safeDelete(EXPORT_DECIMAL_SEPARATOR)
        }
    }

    override val exportDecimalSeparatorFlow: Flow<String> = _preferences.data
        .map {
            it[EXPORT_DECIMAL_SEPARATOR]
                ?: DecimalFormatSymbols.getInstance().decimalSeparator.toString()
        }

    override suspend fun setExportGroupSeparator(value: String) {
        _preferences.edit {
            if (value.isNotBlank())
                it[EXPORT_GROUP_SEPARATOR] = value
            else
                it.safeDelete(EXPORT_GROUP_SEPARATOR)
        }
    }

    override val exportGroupSeparatorFlow: Flow<String> = _preferences.data
        .map {
            it[EXPORT_GROUP_SEPARATOR]
                ?: DecimalFormatSymbols.getInstance().groupingSeparator.toString()
        }

    override suspend fun setExportDateFormat(value: String) {
        _preferences.edit {
            if (value.isNotBlank())
                it[EXPORT_DATE_FORMAT] = value
            else
                it.safeDelete(EXPORT_DATE_FORMAT)
        }
    }

    override val exportDateFormatFlow: Flow<String> = _preferences.data
        .map { it[EXPORT_DATE_FORMAT] ?: (SimpleDateFormat.getDateInstance() as SimpleDateFormat).toPattern() }
        .map {
            if (it.contains("SimpleDateFormat"))
                (SimpleDateFormat.getDateInstance() as SimpleDateFormat).toPattern()
            else
                it
        }

    override suspend fun setExportFieldsOrder(value: String?) {
        _preferences.edit {
            if (!value.isNullOrBlank())
                it[EXPORT_FIELDS_ORDER] = value
            else
                it.safeDelete(EXPORT_FIELDS_ORDER)
        }
    }

    override val exportFieldsOrderFlow: Flow<String?> = _preferences.data
        .map { it[EXPORT_FIELDS_ORDER] }

    private companion object {
        val EXPORT_DECIMAL_SEPARATOR = stringPreferencesKey("export_decimal_separator")
        val EXPORT_GROUP_SEPARATOR = stringPreferencesKey("export_group_separator")
        val EXPORT_DATE_FORMAT = stringPreferencesKey("export_date_format")
        val EXPORT_FIELDS_ORDER = stringPreferencesKey("export_fields_order")

        const val PREFS_NAME = "ExportPreferences"
    }
}