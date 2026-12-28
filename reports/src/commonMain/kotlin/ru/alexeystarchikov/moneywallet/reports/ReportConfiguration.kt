package ru.alexeystarchikov.moneywallet.reports

import androidx.datastore.preferences.core.MutablePreferences
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import kotlin.uuid.Uuid

interface ReportConfiguration {
    fun getDateRange(defaultRange: ReportDateRange): ReportDateRange
    fun getDateRange(dates: Array<LocalDateTime>, defaultRange: ReportDateRange)
    fun isAllTheTime(defaultRange: ReportDateRange): Boolean
    fun setDateRange(value: ReportDateRange, defaultValue: ReportDateRange)
    fun setDates(value: Array<LocalDateTime>)
    var currencyId: Uuid
    var accounts: List<Uuid>?
    var receivers: List<Uuid>?
    fun considerEmptyReceiver(): Boolean
    fun setConsiderEmptyReceiver(value: Boolean)
    var categories: List<Uuid>?
    fun considerEmptyCategory(): Boolean
    fun setConsiderEmptyCategory(value: Boolean)
    var projects: List<Uuid>?
    var tags: List<Uuid>?
    fun withoutTags(): Boolean
    fun setWithoutTags(value: Boolean)
    fun considerEmptyProject(): Boolean
    fun setConsiderEmptyProject(value: Boolean?)
    fun confirmation(): ConfirmStatus
    fun setConfirmStatus(value: ConfirmStatus)
    fun reportFrequency(defaultFrequency: ReportFrequency): ReportFrequency
    var yearStartMonth: LocalDate
    fun setReportFrequency(reportFrequency: ReportFrequency)
    var accountId: Uuid
    fun includeSubcategories(): Boolean
    fun setIncludeSubcategories(value: Boolean)
    fun splitCategories(): Boolean
    fun setSplitCategories(value: Boolean)
    fun splitProjects(): Boolean
    fun setSplitProjects(value: Boolean)
    fun splitReceivers(): Boolean
    fun setSplitReceivers(value: Boolean)

    fun changed(): Boolean
    fun addOnChangeListener(listener: () -> Unit)
    fun saveTo(preferences: MutablePreferences)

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
        const val SplitReceiversName = "SplitReceivers"
        const val WithoutTagsName = "WithoutTags"
        const val YearStartMonthName = "YearStartMonth"
    }
}