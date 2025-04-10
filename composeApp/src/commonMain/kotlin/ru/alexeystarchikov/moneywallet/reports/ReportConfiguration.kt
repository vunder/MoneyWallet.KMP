package ru.alexeystarchikov.moneywallet.reports

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.byUnicodePattern
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import kotlin.uuid.Uuid

class ReportConfiguration(val preferences: MutablePreferences) {
    private var changed = false
    private val changeListeners = mutableListOf<() -> Unit>()

    fun getDateRange(defaultRange: ReportDateRange): ReportDateRange {
        val range =
            ReportDateRange.entries[preferences[intPreferencesKey(DateRangeName)]
                ?: defaultRange.ordinal]
        return if (range == ReportDateRange.Custom &&
            (!preferences.contains(stringPreferencesKey(DateRangeStartName))
                    || !preferences.contains(stringPreferencesKey(DateRangeEndName)))
        ) {
            defaultRange
        } else range
    }

    fun changed(): Boolean {
        return changed
    }

    fun saveTo(preferences: MutablePreferences) {
        preferences.clear()
        val map = this.preferences.asMap()
        for (key in map.keys) {
            val value = map[key]
            when {
                value is Int -> {
                    preferences[intPreferencesKey(key.name)] = value
                }

                value is Long -> {
                    preferences[longPreferencesKey(key.name)] = value
                }

                value is Float -> {
                    preferences[floatPreferencesKey(key.name)] = value
                }

                value is Boolean -> {
                    preferences[booleanPreferencesKey(key.name)] = value
                }

                value is String -> {
                    preferences[stringPreferencesKey(key.name)] = value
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
            && preferences.contains(stringPreferencesKey(DateRangeStartName))
            && preferences.contains(stringPreferencesKey(DateRangeEndName))
        ) {
            try {
                dates[0] = parseDate(preferences[stringPreferencesKey(DateRangeStartName)] ?: "")
                dates[1] = parseDate(preferences[stringPreferencesKey(DateRangeEndName)] ?: "")
            } catch (e: IllegalArgumentException) {
                val properties = mutableMapOf(
                    "Source" to "ReportConfiguration.getDateRange_Custom",
                    "defaultRange" to defaultRange.toString(),
                    "range" to range.toString(),
                    "DateRangeStart" to (preferences[stringPreferencesKey(DateRangeStartName)]
                        ?: ""),
                    "DateRangeEnd" to (preferences[stringPreferencesKey(DateRangeEndName)] ?: "")
                )
                CrashesHelper.logError(e, properties)
            }
        } else {
            range.getDates(dates)
        }
    }

    private val shortPattern: String = "yyyy-MM-dd'T'HH:mm:ss"
    private val fullPattern: String = "yyyy-MM-dd'T'HH:mm:ss.SSS"

    private val fullFormat = LocalDateTime.Format { byUnicodePattern(fullPattern) }
    private val shortFormat = LocalDateTime.Format { byUnicodePattern(shortPattern) }

    @Throws(IllegalArgumentException::class)
    private fun parseDate(dateValue: String?): LocalDateTime {
        if (dateValue.isNullOrBlank()) {
            return currentLocalDateTime()
        }
        return if (dateValue.length + 2 == shortPattern.length)
            shortFormat.parse(dateValue)
        else
            fullFormat.parse(dateValue)
    }

    fun setDateRange(value: ReportDateRange, defaultValue: ReportDateRange) {
        if (value == defaultValue) {
            preferences.remove(intPreferencesKey(DateRangeName))
        } else {
            preferences[intPreferencesKey(DateRangeName)] = value.ordinal
        }
        if (value != ReportDateRange.Custom) {
            preferences.remove(stringPreferencesKey(DateRangeStartName))
            preferences.remove(stringPreferencesKey(DateRangeEndName))
        }
        onChange()
    }

    fun setDates(value: Array<LocalDateTime>) {
        if (value.size == 2) {
            preferences[stringPreferencesKey(DateRangeStartName)] = fullFormat.format(value[0])
            preferences[stringPreferencesKey(DateRangeEndName)] = fullFormat.format(value[1])
            onChange()
        }
    }

    var currencyId: Uuid
        get() = try {
            preferences[stringPreferencesKey(CurrencyIdName)]?.toUUID() ?: emptyGuid()
        } catch (exception: Exception) {
            if (exception !is ClassCastException)
                CrashesHelper.logError(
                    exception, "ReportConfiguration.currencyId",
                    mutableMapOf(
                        "value" to (preferences[stringPreferencesKey(CurrencyIdName)] ?: "<empty>")
                    )
                )
            emptyGuid()
        }
        set(value) {
            preferences[stringPreferencesKey(CurrencyIdName)] = value.asString()
            onChange()
        }

    private fun getList(name: String): List<Uuid>? {
        if (preferences.contains(stringSetPreferencesKey(name))) {
            val value = preferences[stringSetPreferencesKey(name)]
                ?: return emptyList()
            return value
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
            preferences.remove(stringSetPreferencesKey(name))
        } else {
            preferences[stringSetPreferencesKey(name)] = value.map { it.asString() }.toSet()
        }
        onChange()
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
        return preferences[booleanPreferencesKey(IncludeEmptyReceiverName)] ?: true
    }

    fun setConsiderEmptyReceiver(value: Boolean) {
        preferences[booleanPreferencesKey(IncludeEmptyReceiverName)] = value
        onChange()
    }

    var categories: List<Uuid>?
        get() = getList(CategoriesName)
        set(value) {
            setList(CategoriesName, value)
        }

    fun considerEmptyCategory(): Boolean {
        return preferences[booleanPreferencesKey(IncludeEmptyCategoryName)] ?: true
    }

    fun setConsiderEmptyCategory(value: Boolean) {
        preferences[booleanPreferencesKey(IncludeEmptyCategoryName)] = value
        onChange()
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
        return preferences[booleanPreferencesKey(WithoutTagsName)] ?: true
    }

    fun setWithoutTags(value: Boolean) {
        preferences[booleanPreferencesKey(WithoutTagsName)] = value
        onChange()
    }

    fun considerEmptyProject(): Boolean {
        return preferences[booleanPreferencesKey(IncludeEmptyProjectName)] ?: true
    }

    fun setConsiderEmptyProject(value: Boolean?) {
        if (value != null) {
            preferences[booleanPreferencesKey(IncludeEmptyProjectName)] = value
        } else {
            preferences.remove(booleanPreferencesKey(IncludeEmptyProjectName))
        }
        onChange()
    }

    fun confirmation(): ConfirmStatus {
        return ConfirmStatus.entries[preferences[intPreferencesKey(ConfirmStatusName)] ?: 0]
    }

    fun setConfirmStatus(value: ConfirmStatus) {
        preferences[intPreferencesKey(ConfirmStatusName)] = value.ordinal
        onChange()
    }

    fun reportFrequency(defaultFrequency: ReportFrequency): ReportFrequency {
        return ReportFrequency.entries[
            preferences[intPreferencesKey(ReportFrequencyName)] ?: defaultFrequency.ordinal
        ]
    }

    var yearStartMonth
        get() = currentLocalDateTime().date.backToMonth(
            preferences[intPreferencesKey(
                YearStartMonthName
            )] ?: 1
        )
        set(value) {
            preferences[intPreferencesKey(YearStartMonthName)] = value.monthNumber
            onChange()
        }

    fun setReportFrequency(reportFrequency: ReportFrequency) {
        preferences[intPreferencesKey(ReportFrequencyName)] = reportFrequency.ordinal
        onChange()
    }

    var accountId: Uuid
        get() = preferences[stringPreferencesKey(AccountIdName)]?.toUUID() ?: emptyGuid()
        set(value) {
            preferences[stringPreferencesKey(AccountIdName)] = value.asString()
            onChange()
        }

    fun includeSubcategories(): Boolean {
        return preferences[booleanPreferencesKey(IncludeSubcategoriesName)] ?: false
    }

    fun setIncludeSubcategories(value: Boolean) {
        preferences[booleanPreferencesKey(IncludeSubcategoriesName)] = value
        onChange()
    }

    fun splitCategories(): Boolean {
        return preferences[booleanPreferencesKey(SplitCategoriesName)] ?: false
    }

    fun setSplitCategories(value: Boolean) {
        preferences[booleanPreferencesKey(SplitCategoriesName)] = value
        onChange()
    }

    fun splitProjects(): Boolean {
        return preferences[booleanPreferencesKey(SplitProjectsName)] ?: false
    }

    fun setSplitProjects(value: Boolean) {
        preferences[booleanPreferencesKey(SplitProjectsName)] = value
        onChange()
    }

    private fun onChange() {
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
}
