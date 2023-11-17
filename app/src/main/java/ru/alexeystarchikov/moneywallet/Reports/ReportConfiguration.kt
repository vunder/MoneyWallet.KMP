package ru.alexeystarchikov.moneywallet.Reports

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import com.kizitonwose.calendar.core.atStartOfMonth
import ru.alexeystarchikov.moneywallet.Reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.Reports.useCases.backToMonth
import ru.alexeystarchikov.moneywallet.Reports.useCases.toDateAtEndOfDay
import ru.alexeystarchikov.moneywallet.Reports.useCases.toDateWithoutTime
import ru.alexeystarchikov.moneywallet.helpers.*
import java.text.ParseException
import java.text.SimpleDateFormat
import java.time.YearMonth
import java.util.*

class ReportConfiguration(val preferences: SharedPreferences) : OnSharedPreferenceChangeListener {
    private var changed = false
    private var changeListener: (() -> Unit)? = null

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

    fun saveTo(preferences: SharedPreferences) {
        val editor = preferences.edit()
        editor.clear()
        val map = this.preferences.all
        for (key in map.keys) {
            val value = map[key]
            when {
                value is Int -> {
                    editor.putInt(key, value)
                }

                value is Long -> {
                    editor.putLong(key, value)
                }

                value is Float -> {
                    editor.putFloat(key, value)
                }

                value is Boolean -> {
                    editor.putBoolean(key, value)
                }

                value is String -> {
                    editor.putString(key, value as String?)
                }

                value != null -> {
                    for (type in value.javaClass.genericInterfaces) {
                        if (type.toString() == "java.util.Set<E>") {
                            @Suppress("UNCHECKED_CAST")
                            editor.putStringSet(key, value as Set<String?>?)
                        }
                    }
                }
            }
        }
        editor.apply()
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

    fun getDateRange(dates: Array<Date?>, defaultRange: ReportDateRange) {
        val range = getDateRange(defaultRange)
        if (range == ReportDateRange.CustomYear
            && preferences.contains(DateRangeStartName)
        ) {
            try {
                val startDate = parseDate(preferences.getString(DateRangeStartName, ""))
                Calendar.getInstance(Locale.getDefault()).apply {
                    time = startDate
                    val ym = YearMonth.now().backToMonth(this[Calendar.MONTH] + 1)
                    dates[0] = ym.atStartOfMonth().toDateWithoutTime()
                    dates[1] = ym.plusMonths(11)
                        .atEndOfMonth()
                        .toDateAtEndOfDay()
                }
            } catch (e: ParseException) {
                val properties = mutableMapOf(
                    "Source" to "ReportConfiguration.getDateRange_CustomYear",
                    "defaultRange" to defaultRange.toString(),
                    "range" to range.toString(),
                    "DateRangeStart" to (preferences.getString(DateRangeStartName, "") ?: ""),
                    "DateRangeEnd" to (preferences.getString(DateRangeEndName, "") ?: "")
                )
                CrashesHelper.logError(e, properties)
            }
        } else if (range == ReportDateRange.Custom
            && preferences.contains(DateRangeStartName)
            && preferences.contains(DateRangeEndName)
        ) {
            try {
                dates[0] = parseDate(preferences.getString(DateRangeStartName, ""))
                dates[1] = parseDate(preferences.getString(DateRangeEndName, ""))
            } catch (e: ParseException) {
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
    private fun parseDate(dateValue: String?): Date {
        if (dateValue.isNullOrBlank()) {
            return Calendar.getInstance(Locale.getDefault()).time
        }
        val shortPattern = "yyyy-MM-dd'T'HH:mm:ss"
        return if (dateValue.length + 2 == shortPattern.length) {
            SimpleDateFormat(shortPattern, Locale.getDefault()).parse(dateValue)!!
        } else SimpleDateFormat(fullPattern, Locale.getDefault()).parse(dateValue)!!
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

    fun setDates(value: Array<Date?>) {
        if (value.size == 2 && value[0] != null && value[1] != null) {
            preferences.edit()
                .putString(
                    DateRangeStartName,
                    SimpleDateFormat(fullPattern, Locale.getDefault()).format(value[0]!!)
                )
                .putString(
                    DateRangeEndName,
                    SimpleDateFormat(fullPattern, Locale.getDefault()).format(value[1]!!)
                )
                .apply()
        }
    }

    var currencyId: UUID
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

    private fun getList(name: String): List<UUID>? {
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

    private fun setList(name: String, value: List<UUID>?) {
        if (value == null) {
            preferences.edit().remove(name).apply()
        } else {
            preferences.edit().putString(name, value.joinToString(",") { it.asString() }).apply()
        }
    }

    var accounts: List<UUID>?
        get() = getList(AccountsName)
        set(value) {
            setList(AccountsName, value)
        }

    var receivers: List<UUID>?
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

    var categories: List<UUID>?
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

    var projects: List<UUID>?
        get() = getList(ProjectsName)
        set(value) {
            setList(ProjectsName, value)
        }

    var tags: List<UUID>?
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

    fun setReportFrequency(reportFrequency: ReportFrequency) {
        preferences.edit().putInt(ReportFrequencyName, reportFrequency.ordinal).apply()
    }

    var accountId: UUID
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

    fun setOnChangeListener(listener: (() -> Unit)?) {
        changeListener = listener
    }

    private fun raiseChanged() {
        changeListener?.invoke()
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
    }

    init {
        preferences.registerOnSharedPreferenceChangeListener(this)
    }
}
