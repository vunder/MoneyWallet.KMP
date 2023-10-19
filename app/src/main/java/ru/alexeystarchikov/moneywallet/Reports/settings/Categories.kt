package ru.alexeystarchikov.moneywallet.Reports.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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

@Composable
fun SplitCategoriesSelectDialog(
    value: Boolean,
    onSelect: (Boolean?) -> Unit
) {
    Dialog(onDismissRequest = { onSelect(null) }) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(id = R.string.report_settings_split_categories)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = !value,
                            enabled = value,
                            onClick = { onSelect(false) },
                            role = Role.RadioButton
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = !value,
                        onClick = null
                    )
                    Text(
                        modifier = Modifier.padding(start = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        text = stringResource(id = R.string.report_settings_split_categories_false)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = value,
                            enabled = !value,
                            onClick = { onSelect(true) },
                            role = Role.RadioButton
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = value,
                        onClick = null
                    )
                    Text(
                        modifier = Modifier.padding(start = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        text = stringResource(id = R.string.report_settings_split_categories_true)
                    )
                }
            }
        }
    }
}

@Composable
fun IncludeSubcategoriesSelectDialog(
    value: Boolean,
    onSelect: (Boolean?) -> Unit
) {
    Dialog(onDismissRequest = { onSelect(null) }) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(id = R.string.report_settings_include_subcategories)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = !value,
                            enabled = value,
                            onClick = { onSelect(false) },
                            role = Role.RadioButton
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = !value,
                        onClick = null
                    )
                    Text(
                        modifier = Modifier.padding(start = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        text = stringResource(id = R.string.report_settings_include_subcategories_false)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = value,
                            enabled = !value,
                            onClick = { onSelect(true) },
                            role = Role.RadioButton
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = value,
                        onClick = null
                    )
                    Text(
                        modifier = Modifier.padding(start = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        text = stringResource(id = R.string.report_settings_include_subcategories_true)
                    )
                }
            }
        }
    }
}
