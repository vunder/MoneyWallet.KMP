package ru.alexeystarchikov.moneywallet.reports

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.byUnicodePattern
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.backToMonth
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import kotlin.uuid.Uuid

class ReportConfiguration(val preferences: DataStore<Preferences>) {
    private var changed = false
    private val changeListeners = mutableListOf<() -> Unit>()

    suspend fun getDateRange(defaultRange: ReportDateRange): ReportDateRange {
        val intValue = preferences.data
            .map { it[intPreferencesKey(DateRangeName)] ?: defaultRange.ordinal }
            .first()
        val range = ReportDateRange.entries[intValue]
        val doesNotContainsAnyDateRange = preferences.data.map {
            !it.contains(stringPreferencesKey(DateRangeStartName))
                    || !it.contains(stringPreferencesKey(DateRangeEndName))
        }.first()
        return if (range == ReportDateRange.Custom && doesNotContainsAnyDateRange) {
            defaultRange
        } else {
            range
        }
    }

    fun changed(): Boolean = changed

    suspend fun saveTo(preferences: MutablePreferences) {
        preferences.clear()
        this.preferences.data.map {
            val map = it.asMap()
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
        }.first()
        changed = false
    }

    //    public ReportDateRange getDateRange() {
    //        return getDateRange(ReportDateRange.Months3);
    //    }
    //
    //    public boolean isAllTheTime() {
    //        return getDateRange() == ReportDateRange.AllTheTime;
    //    }
    suspend fun isAllTheTime(defaultRange: ReportDateRange): Boolean =
        getDateRange(defaultRange) == ReportDateRange.AllTheTime

    suspend fun getDateRange(dates: Array<LocalDateTime>, defaultRange: ReportDateRange) {
        val range = getDateRange(defaultRange)
        val containsDateRange = preferences.data
            .map {
                it.contains(stringPreferencesKey(DateRangeStartName))
                        && it.contains(stringPreferencesKey(DateRangeEndName))
            }
            .first()
        if (range == ReportDateRange.Custom && containsDateRange) {
            preferences.data
                .map {
                    dates[0] =
                        parseDate(it[stringPreferencesKey(DateRangeStartName)] ?: "")
                    dates[1] =
                        parseDate(it[stringPreferencesKey(DateRangeEndName)] ?: "")
                }
                .first()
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

    suspend fun setDateRange(value: ReportDateRange, defaultValue: ReportDateRange) {
        preferences.edit {
            if (value == defaultValue) {
                it.remove(intPreferencesKey(DateRangeName))
            } else {
                it[intPreferencesKey(DateRangeName)] = value.ordinal
            }
            if (value != ReportDateRange.Custom) {
                it.remove(stringPreferencesKey(DateRangeStartName))
                it.remove(stringPreferencesKey(DateRangeEndName))
            }
        }
        onChange()
    }

    suspend fun setDates(value: Array<LocalDateTime>) {
        if (value.size == 2) {
            preferences.edit {
                it[stringPreferencesKey(DateRangeStartName)] = fullFormat.format(value[0])
                it[stringPreferencesKey(DateRangeEndName)] = fullFormat.format(value[1])
            }
            onChange()
        }
    }

    suspend fun getCurrencyId(): Uuid = preferences.data
        .map { it[stringPreferencesKey(CurrencyIdName)]?.toUUID() ?: emptyGuid() }
        .first()

    suspend fun setCurrencyId(value: Uuid) {
        preferences.edit { it[stringPreferencesKey(CurrencyIdName)] = value.asString() }
        onChange()
    }

    private suspend fun getList(name: String): List<Uuid>? =
        preferences.data.map {
            if (it.contains(stringPreferencesKey(name))) {
                val value = it[stringPreferencesKey(name)] ?: ""
                if (value.isBlank()) {
                    return@map emptyList()
                }
                return@map value.split(",".toRegex())
                    .map {
                        try {
                            it.toUUID()
                        } catch (ignored: IllegalArgumentException) {
                            emptyGuid()
                        }
                    }
                    .filter { x -> x.isNotEmpty() }
            } else {
                return@map null
            }
        }.first()

    private suspend fun setList(name: String, value: List<Uuid>?) {
        preferences.edit {
            if (value == null) {
                it.remove(stringPreferencesKey(name))
            } else {
                it[stringPreferencesKey(name)] = value.joinToString(",") { x -> x.asString() }
            }
        }
        onChange()
    }

    suspend fun getAccounts(): List<Uuid>? = getList(AccountsName)
    suspend fun setAccounts(value: List<Uuid>?) = setList(AccountsName, value)

    suspend fun getReceivers(): List<Uuid>? = getList(ReceiversName)
    suspend fun setReceivers(value: List<Uuid>?) = setList(ReceiversName, value)

    suspend fun considerEmptyReceiver(): Boolean = preferences.data
        .map { it[booleanPreferencesKey(IncludeEmptyReceiverName)] ?: true }
        .first()


    suspend fun setConsiderEmptyReceiver(value: Boolean) {
        preferences.edit { it[booleanPreferencesKey(IncludeEmptyReceiverName)] = value }
        onChange()
    }

    suspend fun getCategories(): List<Uuid>? = getList(CategoriesName)
    suspend fun setCategories(value: List<Uuid>?) = setList(CategoriesName, value)

    suspend fun considerEmptyCategory(): Boolean = preferences.data
        .map { it[booleanPreferencesKey(IncludeEmptyCategoryName)] ?: true }
        .first()

    suspend fun setConsiderEmptyCategory(value: Boolean) {
        preferences.edit { it[booleanPreferencesKey(IncludeEmptyCategoryName)] = value }
        onChange()
    }

    suspend fun getProjects(): List<Uuid>? = getList(ProjectsName)
    suspend fun setProjects(value: List<Uuid>?) = setList(ProjectsName, value)

    suspend fun getTags(): List<Uuid>? = getList(TagsName)
    suspend fun setTags(value: List<Uuid>?) = setList(TagsName, value)

    suspend fun withoutTags(): Boolean = preferences.data
        .map { it[booleanPreferencesKey(WithoutTagsName)] ?: true }
        .first()

    suspend fun setWithoutTags(value: Boolean) {
        preferences.edit { it[booleanPreferencesKey(WithoutTagsName)] = value }
        onChange()
    }

    suspend fun considerEmptyProject(): Boolean = preferences.data
        .map { it[booleanPreferencesKey(IncludeEmptyProjectName)] ?: true }
        .first()

    suspend fun setConsiderEmptyProject(value: Boolean?) {
        preferences.edit {
            if (value != null) {
                it[booleanPreferencesKey(IncludeEmptyProjectName)] = value
            } else {
                it.remove(booleanPreferencesKey(IncludeEmptyProjectName))
            }
        }
        onChange()
    }

    suspend fun confirmation(): ConfirmStatus = preferences.data
        .map { it[intPreferencesKey(ConfirmStatusName)] ?: 0 }
        .map { ConfirmStatus.entries[it] }
        .first()

    suspend fun setConfirmStatus(value: ConfirmStatus) {
        preferences.edit { it[intPreferencesKey(ConfirmStatusName)] = value.ordinal }
        onChange()
    }

    suspend fun reportFrequency(defaultFrequency: ReportFrequency): ReportFrequency =
        preferences.data
            .map { it[intPreferencesKey(ReportFrequencyName)] ?: defaultFrequency.ordinal }
            .map { ReportFrequency.entries[it] }
            .first()

    suspend fun getYearStartMonth(): LocalDate = preferences.data
        .map { it[intPreferencesKey(YearStartMonthName)] ?: 1 }
        .map { currentLocalDateTime().date.backToMonth(it) }
        .first()

    suspend fun setYearStartMonth(value: LocalDate) {
        preferences.edit { it[intPreferencesKey(YearStartMonthName)] = value.monthNumber }
        onChange()
    }

    suspend fun setReportFrequency(reportFrequency: ReportFrequency) {
        preferences.edit { it[intPreferencesKey(ReportFrequencyName)] = reportFrequency.ordinal }
        onChange()
    }

    suspend fun getAccountId(): Uuid = preferences.data
        .map { it[stringPreferencesKey(AccountIdName)]?.toUUID() ?: emptyGuid() }
        .first()

    suspend fun setAccountId(value: Uuid) {
        preferences.edit { it[stringPreferencesKey(AccountIdName)] = value.asString() }
        onChange()
    }

    suspend fun includeSubcategories(): Boolean = preferences.data
        .map { it[booleanPreferencesKey(IncludeSubcategoriesName)] ?: false }
        .first()

    suspend fun setIncludeSubcategories(value: Boolean) {
        preferences.edit { it[booleanPreferencesKey(IncludeSubcategoriesName)] = value }
        onChange()
    }

    suspend fun splitCategories(): Boolean = preferences.data
        .map { it[booleanPreferencesKey(SplitCategoriesName)] ?: false }
        .first()

    suspend fun setSplitCategories(value: Boolean) {
        preferences.edit { it[booleanPreferencesKey(SplitCategoriesName)] = value }
        onChange()
    }

    suspend fun splitProjects(): Boolean = preferences.data
        .map { it[booleanPreferencesKey(SplitProjectsName)] ?: false }
        .first()

    suspend fun setSplitProjects(value: Boolean) {
        preferences.edit { it[booleanPreferencesKey(SplitProjectsName)] = value }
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
