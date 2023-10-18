package ru.alexeystarchikov.moneywallet.Reports.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import kotlin.math.max
import kotlin.math.min

@Composable
fun getReportCategoriesSettingsValue(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    val categories = configuration.categories
    val includeEmpty = configuration.considerEmptyCategory()
    return if (categories == null) {
        stringResource(
            if (includeEmpty)
                R.string.report_settings_categories_any_category
            else
                R.string.report_settings_categories_all_not_empty_category
        )
    } else {
        val categoryNames = ArrayList<String>()
        if (includeEmpty) {
            categoryNames.add(stringResource(R.string.report_settings_categories_empty_category))
        }
        categoryNames.addAll(categories.mapNotNull { database.categoryDao[it]?.name })
        var idx = min(3, categoryNames.size - if (includeEmpty) 1 else 0)
        idx = max(0, idx)
        var value = categoryNames.subList(0, idx).joinToString(", ")
        if (categories.size > min(if (includeEmpty) 2 else 3, categories.size)) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportIncomeCategoriesSettingsValue(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    val categories = configuration.categories
    return if (categories == null) {
        stringResource(R.string.report_settings_categories_all_income_categories)
    } else {
        var value =
            categories.map { database.categoryDao[it] }.mapNotNull { it?.name }
                .take(3).joinToString(", ")
        if (categories.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportExpenseCategoriesSettingsValue(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    val categories = configuration.categories
    return if (categories == null) {
        stringResource(R.string.report_settings_categories_all_expense_categories)
    } else {
        var value =
            categories.map { database.categoryDao[it] }.mapNotNull { it?.name }
                .take(3).joinToString(", ")
        if (categories.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportSeveralCategoriesSettingsValue(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    var categories = configuration.categories
    if (categories == null) {
        val topCategories = database.categoryDao.getTopFrequentCategories(5)
        if (topCategories.isNotEmpty()) {
            categories = topCategories.map { it.id }
        }
    }
    return if (categories == null) {
        "???"
    } else {
        var value =
            categories.map { database.categoryDao[it] }.mapNotNull { it?.name }
                .take(3).joinToString(", ")
        if (categories.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportSplitCategoriesSettingsValue(value: Boolean): String =
    stringResource(if (value) R.string.report_settings_split_categories_true else R.string.report_settings_split_categories_false)

@Composable
fun getReportIncludeSubcategoriesSettingsValue(value: Boolean): String =
    stringResource(if (value) R.string.report_settings_include_subcategories_true else R.string.report_settings_include_subcategories_false)
