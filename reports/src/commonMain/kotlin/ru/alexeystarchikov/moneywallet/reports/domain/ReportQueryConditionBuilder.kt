package ru.alexeystarchikov.moneywallet.reports.domain

interface ReportQueryConditionBuilder {
    fun applyAccountsFilter(table: String = "Transaction"): ReportQueryConditionBuilder
    fun applyReceiversFilter(table: String = "Transaction"): ReportQueryConditionBuilder
    fun hasCategories(): Boolean
    fun applyCategoriesFilter(table: String): ReportQueryConditionBuilder
    fun hasProjects(): Boolean
    fun applyProjectsFilter(table: String): ReportQueryConditionBuilder
    fun applyConfirmationFilter(table: String = "Transaction"): ReportQueryConditionBuilder
    fun applyTagsFilter(table: String = "Transaction"): ReportQueryConditionBuilder
    fun append(query: String): ReportQueryConditionBuilder
    fun build(): String
}