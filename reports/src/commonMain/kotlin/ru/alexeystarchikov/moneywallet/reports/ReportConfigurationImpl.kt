package ru.alexeystarchikov.moneywallet.reports

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.number
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import kotlin.uuid.Uuid

@OptIn(FormatStringsInDatetimeFormats::class)
class ReportConfigurationImpl(
    val preferences: MutablePreferences,
    private val crashLogger: CrashLogger
) : ReportConfiguration {
    private var changed = false
    private val changeListeners = mutableListOf<() -> Unit>()

    override fun getDateRange(defaultRange: ReportDateRange): ReportDateRange {
        val range =
            ReportDateRange.entries[preferences[intPreferencesKey(ReportConfiguration.DateRangeName)]
                ?: defaultRange.ordinal]
        return if (range == ReportDateRange.Custom &&
            (!preferences.contains(stringPreferencesKey(ReportConfiguration.DateRangeStartName))
                    || !preferences.contains(stringPreferencesKey(ReportConfiguration.DateRangeEndName)))
        ) {
            defaultRange
        } else range
    }

    override fun changed(): Boolean {
        return changed
    }

    override fun saveTo(preferences: MutablePreferences) {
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

                value is Set<*> -> {
                    preferences[stringSetPreferencesKey(key.name)] =
                        value
                            .map { x -> x as? String ?: x.toString() }
                            .toSet()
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
    override fun isAllTheTime(defaultRange: ReportDateRange): Boolean {
        return getDateRange(defaultRange) == ReportDateRange.AllTheTime
    }

    override fun getDateRange(dates: Array<LocalDateTime>, defaultRange: ReportDateRange) {
        val range = getDateRange(defaultRange)
        if (range == ReportDateRange.Custom
            && preferences.contains(stringPreferencesKey(ReportConfiguration.DateRangeStartName))
            && preferences.contains(stringPreferencesKey(ReportConfiguration.DateRangeEndName))
        ) {
            try {
                dates[0] = parseDate(
                    preferences[stringPreferencesKey(ReportConfiguration.DateRangeStartName)] ?: ""
                )
                dates[1] = parseDate(
                    preferences[stringPreferencesKey(ReportConfiguration.DateRangeEndName)] ?: ""
                )
            } catch (e: IllegalArgumentException) {
                val properties = mutableMapOf(
                    "Source" to "ReportConfiguration.getDateRange_Custom",
                    "defaultRange" to defaultRange.toString(),
                    "range" to range.toString(),
                    "DateRangeStart" to (preferences[stringPreferencesKey(ReportConfiguration.DateRangeStartName)]
                        ?: ""),
                    "DateRangeEnd" to (preferences[stringPreferencesKey(ReportConfiguration.DateRangeEndName)]
                        ?: "")
                )
                crashLogger.logError(e, properties)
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

    override fun setDateRange(value: ReportDateRange, defaultValue: ReportDateRange) {
        if (value == defaultValue) {
            preferences.remove(intPreferencesKey(ReportConfiguration.DateRangeName))
        } else {
            preferences[intPreferencesKey(ReportConfiguration.DateRangeName)] = value.ordinal
        }
        if (value != ReportDateRange.Custom) {
            preferences.remove(stringPreferencesKey(ReportConfiguration.DateRangeStartName))
            preferences.remove(stringPreferencesKey(ReportConfiguration.DateRangeEndName))
        }
        onChange()
    }

    override fun setDates(value: Array<LocalDateTime>) {
        if (value.size == 2) {
            preferences[stringPreferencesKey(ReportConfiguration.DateRangeStartName)] =
                fullFormat.format(value[0])
            preferences[stringPreferencesKey(ReportConfiguration.DateRangeEndName)] =
                fullFormat.format(value[1])
            onChange()
        }
    }

    override var currencyId: Uuid
        get() = try {
            preferences[stringPreferencesKey(ReportConfiguration.CurrencyIdName)]?.toUUID()
                ?: emptyGuid()
        } catch (exception: Exception) {
            if (exception !is ClassCastException)
                crashLogger.logError(
                    exception, "ReportConfiguration.currencyId",
                    mutableMapOf(
                        "value" to (preferences[stringPreferencesKey(ReportConfiguration.CurrencyIdName)]
                            ?: "<empty>")
                    )
                )
            emptyGuid()
        }
        set(value) {
            preferences[stringPreferencesKey(ReportConfiguration.CurrencyIdName)] = value.asString()
            onChange()
        }

    private fun getList(name: String): List<Uuid>? {
        if (preferences.contains(stringSetPreferencesKey(name))) {
            val value = preferences[stringSetPreferencesKey(name)]
            if (value == null) {
                preferences.remove(stringSetPreferencesKey(name))
                return null
            }
            if (value.isEmpty())
                return emptyList()
            return value
                .filter { it.isNotBlank() }
                .mapNotNull {
                    try {
                        it.toUUID()
                    } catch (ex: Exception) {
                        crashLogger.logError(
                            ex,
                            "ReportConfigurationImpl.getList",
                            mutableMapOf(
                                "name" to name,
                                "item" to it,
                                "value" to value.joinToString(",")
                            )
                        )
                        null
                    }
                }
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

    override var accounts: List<Uuid>?
        get() = getList(ReportConfiguration.AccountsName)
        set(value) {
            setList(ReportConfiguration.AccountsName, value)
        }

    override var receivers: List<Uuid>?
        get() = getList(ReportConfiguration.ReceiversName)
        set(value) {
            setList(ReportConfiguration.ReceiversName, value)
        }

    override fun considerEmptyReceiver(): Boolean {
        return preferences[booleanPreferencesKey(ReportConfiguration.IncludeEmptyReceiverName)]
            ?: true
    }

    override fun setConsiderEmptyReceiver(value: Boolean) {
        preferences[booleanPreferencesKey(ReportConfiguration.IncludeEmptyReceiverName)] = value
        onChange()
    }

    override var categories: List<Uuid>?
        get() = getList(ReportConfiguration.CategoriesName)
        set(value) {
            setList(ReportConfiguration.CategoriesName, value)
        }

    override fun considerEmptyCategory(): Boolean {
        return preferences[booleanPreferencesKey(ReportConfiguration.IncludeEmptyCategoryName)]
            ?: true
    }

    override fun setConsiderEmptyCategory(value: Boolean) {
        preferences[booleanPreferencesKey(ReportConfiguration.IncludeEmptyCategoryName)] = value
        onChange()
    }

    override var projects: List<Uuid>?
        get() = getList(ReportConfiguration.ProjectsName)
        set(value) {
            setList(ReportConfiguration.ProjectsName, value)
        }

    override var tags: List<Uuid>?
        get() = getList(ReportConfiguration.TagsName)
        set(value) {
            setList(ReportConfiguration.TagsName, value)
        }

    override fun withoutTags(): Boolean {
        return preferences[booleanPreferencesKey(ReportConfiguration.WithoutTagsName)] ?: true
    }

    override fun setWithoutTags(value: Boolean) {
        preferences[booleanPreferencesKey(ReportConfiguration.WithoutTagsName)] = value
        onChange()
    }

    override fun considerEmptyProject(): Boolean {
        return preferences[booleanPreferencesKey(ReportConfiguration.IncludeEmptyProjectName)]
            ?: true
    }

    override fun setConsiderEmptyProject(value: Boolean?) {
        if (value != null) {
            preferences[booleanPreferencesKey(ReportConfiguration.IncludeEmptyProjectName)] = value
        } else {
            preferences.remove(booleanPreferencesKey(ReportConfiguration.IncludeEmptyProjectName))
        }
        onChange()
    }

    override fun confirmation(): ConfirmStatus {
        return ConfirmStatus.entries[preferences[intPreferencesKey(ReportConfiguration.ConfirmStatusName)]
            ?: 0]
    }

    override fun setConfirmStatus(value: ConfirmStatus) {
        preferences[intPreferencesKey(ReportConfiguration.ConfirmStatusName)] = value.ordinal
        onChange()
    }

    override fun reportFrequency(defaultFrequency: ReportFrequency): ReportFrequency {
        return ReportFrequency.entries[
            preferences[intPreferencesKey(ReportConfiguration.ReportFrequencyName)]
                ?: defaultFrequency.ordinal
        ]
    }

    override var yearStartMonth: LocalDate
        get() = currentLocalDateTime().date.backToMonth(
            preferences[intPreferencesKey(
                ReportConfiguration.YearStartMonthName
            )] ?: 1
        )
        set(value) {
            preferences[intPreferencesKey(ReportConfiguration.YearStartMonthName)] =
                value.month.number
            onChange()
        }

    override fun setReportFrequency(reportFrequency: ReportFrequency) {
        preferences[intPreferencesKey(ReportConfiguration.ReportFrequencyName)] =
            reportFrequency.ordinal
        onChange()
    }

    override var accountId: Uuid
        get() = preferences[stringPreferencesKey(ReportConfiguration.AccountIdName)]?.toUUID()
            ?: emptyGuid()
        set(value) {
            preferences[stringPreferencesKey(ReportConfiguration.AccountIdName)] = value.asString()
            onChange()
        }

    override fun includeSubcategories(): Boolean {
        return preferences[booleanPreferencesKey(ReportConfiguration.IncludeSubcategoriesName)]
            ?: false
    }

    override fun setIncludeSubcategories(value: Boolean) {
        preferences[booleanPreferencesKey(ReportConfiguration.IncludeSubcategoriesName)] = value
        onChange()
    }

    override fun splitCategories(): Boolean {
        return preferences[booleanPreferencesKey(ReportConfiguration.SplitCategoriesName)] ?: false
    }

    override fun setSplitCategories(value: Boolean) {
        preferences[booleanPreferencesKey(ReportConfiguration.SplitCategoriesName)] = value
        onChange()
    }

    override fun splitProjects(): Boolean {
        return preferences[booleanPreferencesKey(ReportConfiguration.SplitProjectsName)] ?: false
    }

    override fun setSplitProjects(value: Boolean) {
        preferences[booleanPreferencesKey(ReportConfiguration.SplitProjectsName)] = value
        onChange()
    }

    override fun splitReceivers(): Boolean {
        return preferences[booleanPreferencesKey(ReportConfiguration.SplitReceiversName)] ?: false
    }

    override fun setSplitReceivers(value: Boolean) {
        preferences[booleanPreferencesKey(ReportConfiguration.SplitReceiversName)] = value
        onChange()
    }

    private fun onChange() {
        changed = true
        raiseChanged()
    }

    override fun addOnChangeListener(listener: () -> Unit) {
        changeListeners.add(listener)
    }

    private fun raiseChanged() {
        changeListeners.forEach { it.invoke() }
    }

}
