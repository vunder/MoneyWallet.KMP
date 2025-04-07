package ru.alexeystarchikov.moneywallet.reports

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import androidx.core.content.edit
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.*
import kotlin.uuid.Uuid

class ReportConfiguration(val preferences: SharedPreferences) : OnSharedPreferenceChangeListener {
    private var changed = false
    private val changeListeners = mutableListOf<() -> Unit>()

    fun getDateRange(defaultRange: ReportDateRange): ReportDateRange {
        val range =
            ReportDateRange.entries[preferences.getInt(DateRangeName, defaultRange.ordinal)]
        return if (range == ReportDateRange.Custom &&
            (!preferences.contains(DateRangeStartName) || !preferences.contains(DateRangeEndName))
        ) {
            defaultRange
        } else range
    }

    fun changed(): Boolean {
        return changed
    }

    fun saveTo(preferences: MutablePreferences) {
        preferences.clear()
        val map = this.preferences.all
        for (key in map.keys) {
            val value = map[key]
            when {
                value is Int -> {
                    preferences[intPreferencesKey(key)] = value
                }

                value is Long -> {
                    preferences[longPreferencesKey(key)] = value
                }

                value is Float -> {
                    preferences[floatPreferencesKey(key)] = value
                }

                value is Boolean -> {
                    preferences[booleanPreferencesKey(key)] = value
                }

                value is String -> {
                    preferences[stringPreferencesKey(key)] = value
                }

                value != null -> {
                    Log.e(
                        "",
                        "ReportConfiguration.saveTo: Do not know what to do with $value, of type ${value::class}"
                    )
//                    for (type in value.javaClass.genericInterfaces) {
//                        if (type.toString() == "java.util.Set<E>") {
//                            @Suppress("UNCHECKED_CAST")
//                            preferences[stringSetPreferencesKey(key)] = value as Set<String>
//                        }
//                    }
                }
            }
        }
        changed = false
    }

    //    public ReportDateRange getDateRange() {
    //        return getDateRange(ReportDateRange.Months3);
    //    }
    //
    //    public boolean isAllTheTime() {
    //        return getDateRange() == ReportDateRange.AllTheTime;
    //    }
    fun isAllTheTime(defaultRange: ReportDateRange): Boolean {
        return getDateRange(defaultRange) == ReportDateRange.AllTheTime
    }

    fun getDateRange(dates: Array<LocalDateTime>, defaultRange: ReportDateRange) {
        val range = getDateRange(defaultRange)
        if (range == ReportDateRange.Custom
            && preferences.contains(DateRangeStartName)
            && preferences.contains(DateRangeEndName)
        ) {
            try {
                dates[0] = parseDate(preferences.getString(DateRangeStartName, ""))
                dates[1] = parseDate(preferences.getString(DateRangeEndName, ""))
            } catch (e: java.time.format.DateTimeParseException) {
                val properties = mutableMapOf(
                    "Source" to "ReportConfiguration.getDateRange_Custom",
                    "defaultRange" to defaultRange.toString(),
                    "range" to range.toString(),
                    "DateRangeStart" to (preferences.getString(DateRangeStartName, "") ?: ""),
                    "DateRangeEnd" to (preferences.getString(DateRangeEndName, "") ?: "")
                )
                CrashesHelper.logError(e, properties)
            }
        } else {
            range.getDates(dates)
        }
    }

    private val fullPattern = "yyyy-MM-dd'T'HH:mm:ss.SSS"

    @Throws(ParseException::class)
    private fun parseDate(dateValue: String?): LocalDateTime {
        if (dateValue.isNullOrBlank()) {
            return currentLocalDateTime()
        }
        val shortPattern = "yyyy-MM-dd'T'HH:mm:ss"
        return if (dateValue.length + 2 == shortPattern.length)
            SimpleDateFormat(shortPattern, Locale.getDefault()).parse(dateValue)!!.toLocalDateTime()
        else
            SimpleDateFormat(fullPattern, Locale.getDefault()).parse(dateValue)!!.toLocalDateTime()
    }

    fun setDateRange(value: ReportDateRange, defaultValue: ReportDateRange) {
        val editor = preferences.edit()
        if (value == defaultValue) {
            editor.remove(DateRangeName)
        } else {
            editor.putInt(DateRangeName, value.ordinal)
        }
        if (value != ReportDateRange.Custom) {
            editor.remove(DateRangeStartName).remove(DateRangeEndName)
        }
        editor.apply()
    }

    fun setDates(value: Array<LocalDateTime>) {
        if (value.size == 2) {
            preferences.edit()
                .putString(
                    DateRangeStartName,
                    SimpleDateFormat(fullPattern, Locale.getDefault()).format(value[0].toDate())
                )
                .putString(
                    DateRangeEndName,
                    SimpleDateFormat(fullPattern, Locale.getDefault()).format(value[1].toDate())
                )
                .apply()
        }
    }

    var currencyId: Uuid
        get() = try {
            preferences.getUUID(CurrencyIdName)
        } catch (exception: Exception) {
            if (exception !is ClassCastException)
                CrashesHelper.logError(
                    exception, "ReportConfiguration.currencyId",
                    mutableMapOf(
                        "value" to (preferences.getString(CurrencyIdName, "") ?: "<empty>")
                    )
                )
            emptyGuid()
        }
        set(value) {
            preferences.edit().putUUID(CurrencyIdName, value).apply()
        }

    private fun getList(name: String): List<Uuid>? {
        if (preferences.contains(name)) {
            val value = preferences.getString(name, "")
            if (value.isNullOrBlank()) {
                return emptyList()
            }
            return value.split(",".toRegex())
                .map {
                    try {
                        it.toUUID()
                    } catch (ignored: IllegalArgumentException) {
                        emptyGuid()
                    }
                }
                .filter { it.isNotEmpty() }
        }
        return null
    }

    private fun setList(name: String, value: List<Uuid>?) {
        if (value == null) {
            preferences.edit().remove(name).apply()
        } else {
            preferences.edit().putString(name, value.joinToString(",") { it.asString() }).apply()
        }
    }

    var accounts: List<Uuid>?
        get() = getList(AccountsName)
        set(value) {
            setList(AccountsName, value)
        }

    var receivers: List<Uuid>?
        get() = getList(ReceiversName)
        set(value) {
            setList(ReceiversName, value)
        }

    fun considerEmptyReceiver(): Boolean {
        return preferences.getBoolean(IncludeEmptyReceiverName, true)
    }

    fun setConsiderEmptyReceiver(value: Boolean) {
        preferences.edit().putBoolean(IncludeEmptyReceiverName, value).apply()
    }

    var categories: List<Uuid>?
        get() = getList(CategoriesName)
        set(value) {
            setList(CategoriesName, value)
        }

    fun considerEmptyCategory(): Boolean {
        return preferences.getBoolean(IncludeEmptyCategoryName, true)
    }

    fun setConsiderEmptyCategory(value: Boolean) {
        preferences.edit().putBoolean(IncludeEmptyCategoryName, value).apply()
    }

    var projects: List<Uuid>?
        get() = getList(ProjectsName)
        set(value) {
            setList(ProjectsName, value)
        }

    var tags: List<Uuid>?
        get() = getList(TagsName)
        set(value) {
            setList(TagsName, value)
        }

    fun withoutTags(): Boolean {
        return preferences.getBoolean(WithoutTagsName, true)
    }

    fun setWithoutTags(value: Boolean) {
        preferences.edit().putBoolean(WithoutTagsName, value).apply()
    }

    fun considerEmptyProject(): Boolean {
        return preferences.getBoolean(IncludeEmptyProjectName, true)
    }

    fun setConsiderEmptyProject(value: Boolean?) {
        val editor = preferences.edit()
        if (value != null) {
            editor.putBoolean(IncludeEmptyProjectName, value)
        } else {
            editor.remove(IncludeEmptyProjectName)
        }
        editor.apply()
    }

    fun confirmation(): ConfirmStatus {
        return ConfirmStatus.entries[preferences.getInt(ConfirmStatusName, 0)]
    }

    fun setConfirmStatus(value: ConfirmStatus) {
        preferences.edit().putInt(ConfirmStatusName, value.ordinal).apply()
    }

    fun reportFrequency(defaultFrequency: ReportFrequency): ReportFrequency {
        return ReportFrequency.entries[preferences.getInt(
            ReportFrequencyName,
            defaultFrequency.ordinal
        )]
    }

    var yearStartMonth
        get() = currentLocalDateTime().date.backToMonth(preferences.getInt(YearStartMonthName, 1))
        set(value) {
            preferences.edit {
                putInt(YearStartMonthName, value.monthNumber)
            }
        }

    fun setReportFrequency(reportFrequency: ReportFrequency) {
        preferences.edit().putInt(ReportFrequencyName, reportFrequency.ordinal).apply()
    }

    var accountId: Uuid
        get() = preferences.getUUID(AccountIdName)
        set(value) {
            preferences.edit().putUUID(AccountIdName, value).apply()
        }

    fun includeSubcategories(): Boolean {
        return preferences.getBoolean(IncludeSubcategoriesName, false)
    }

    fun setIncludeSubcategories(value: Boolean) {
        preferences.edit().putBoolean(IncludeSubcategoriesName, value).apply()
    }

    fun splitCategories(): Boolean {
        return preferences.getBoolean(SplitCategoriesName, false)
    }

    fun setSplitCategories(value: Boolean) {
        preferences.edit().putBoolean(SplitCategoriesName, value).apply()
    }

    fun splitProjects(): Boolean {
        return preferences.getBoolean(SplitProjectsName, false)
    }

    fun setSplitProjects(value: Boolean) {
        preferences.edit().putBoolean(SplitProjectsName, value).apply()
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
        changed = true
        raiseChanged()
    }

    fun addOnChangeListener(listener: () -> Unit) {
        changeListeners.add(listener)
    }

    private fun raiseChanged() {
        changeListeners.forEach { it.invoke() }
    }

    companion object {
        const val DateRangeName = "DateRangeType"
        const val DateRangeStartName = "DateRangeStart"
        const val DateRangeEndName = "DateRangeEnd"
        const val CurrencyIdName = "CurrencyID"
        const val AccountsName = "Accounts"
        const val ReceiversName = "Receivers"
        const val TagsName = "Tags"
        const val CategoriesName = "Categories"
        const val ProjectsName = "Projects"
        const val IncludeEmptyReceiverName = "IncludeEmptyReceiver"
        const val IncludeEmptyCategoryName = "IncludeEmptyCategory"
        const val IncludeEmptyProjectName = "IncludeEmptyProject"
        const val ConfirmStatusName = "TransactionConfirmStatus"
        const val ReportFrequencyName = "DatePeriod"
        const val AccountIdName = "AccountID"
        const val IncludeSubcategoriesName = "IncludeSubcategories"
        const val SplitCategoriesName = "SplitCategories"
        const val SplitProjectsName = "SplitProjects"
        const val WithoutTagsName = "WithoutTags"
        const val YearStartMonthName = "YearStartMonth"
    }

    init {
        preferences.registerOnSharedPreferenceChangeListener(this)
    }
}
