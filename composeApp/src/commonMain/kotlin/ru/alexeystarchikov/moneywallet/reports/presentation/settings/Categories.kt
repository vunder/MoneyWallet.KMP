package ru.alexeystarchikov.moneywallet.reports.presentation.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.report_settings_categories_all_expense_categories
import moneywallet.composeapp.generated.resources.report_settings_categories_all_income_categories
import moneywallet.composeapp.generated.resources.report_settings_categories_all_not_empty_category
import moneywallet.composeapp.generated.resources.report_settings_categories_any_category
import moneywallet.composeapp.generated.resources.report_settings_categories_empty_category
import moneywallet.composeapp.generated.resources.report_settings_include_subcategories
import moneywallet.composeapp.generated.resources.report_settings_include_subcategories_false
import moneywallet.composeapp.generated.resources.report_settings_include_subcategories_true
import moneywallet.composeapp.generated.resources.report_settings_split_categories
import moneywallet.composeapp.generated.resources.report_settings_split_categories_false
import moneywallet.composeapp.generated.resources.report_settings_split_categories_true
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel

@Composable
fun getReportCategoriesSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val categories by viewModel.categories.collectAsState(initial = null)
    val includeEmpty by viewModel.considerEmptyCategory.collectAsState(initial = false)
    return if (categories == null) {
        stringResource(
            if (includeEmpty)
                Res.string.report_settings_categories_any_category
            else
                Res.string.report_settings_categories_all_not_empty_category
        )
    } else {
        val allCategories by viewModel.allCategories.collectAsState(initial = emptyList())
        val categoryNames = ArrayList<String>()
        if (includeEmpty) {
            categoryNames.add(stringResource(Res.string.report_settings_categories_empty_category))
        }
        categoryNames.addAll(allCategories.filter { categories?.contains(it.id) == true }
            .map { it.name })
        val idx = categoryNames.size.coerceIn(0, 3)
        var value = categoryNames.subList(0, idx).joinToString(", ")
        if (categoryNames.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportIncomeCategoriesSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val categories by viewModel.categories.collectAsState(initial = null)
    return if (categories == null) {
        stringResource(Res.string.report_settings_categories_all_income_categories)
    } else {
        val allCategories by viewModel.allCategories.collectAsState(initial = emptyList())
        var value = allCategories.filter { categories?.contains(it.id) == true }.map { it.name }
            .take(3).joinToString(", ")
        if (categories!!.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportExpenseCategoriesSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val categories by viewModel.categories.collectAsState(initial = null)
    return if (categories == null) {
        stringResource(Res.string.report_settings_categories_all_expense_categories)
    } else {
        val allCategories by viewModel.allCategories.collectAsState(initial = emptyList())
        var value = allCategories.filter { categories?.contains(it.id) == true }.map { it.name }
            .take(3).joinToString(", ")
        if (categories!!.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportSeveralCategoriesSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val result by viewModel.severalCategoriesText.collectAsState(initial = "")
    return result
}

@Composable
fun getReportSplitCategoriesSettingsValue(value: State<Boolean>): String =
    stringResource(
        if (value.value)
            Res.string.report_settings_split_categories_true
        else
            Res.string.report_settings_split_categories_false
    )

@Composable
fun getReportIncludeSubcategoriesSettingsValue(value: State<Boolean>): String =
    stringResource(
        if (value.value)
            Res.string.report_settings_include_subcategories_true
        else
            Res.string.report_settings_include_subcategories_false
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitCategoriesSelectDialog(
    value: Boolean,
    onSelect: (Boolean?) -> Unit
) {
    BasicAlertDialog(onDismissRequest = { onSelect(null) }) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(Res.string.report_settings_split_categories)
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
                        text = stringResource(Res.string.report_settings_split_categories_false)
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
                        text = stringResource(Res.string.report_settings_split_categories_true)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncludeSubcategoriesSelectDialog(
    value: Boolean,
    onSelect: (Boolean?) -> Unit
) {
    BasicAlertDialog(onDismissRequest = { onSelect(null) }) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(Res.string.report_settings_include_subcategories)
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
                        text = stringResource(Res.string.report_settings_include_subcategories_false)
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
                        text = stringResource(Res.string.report_settings_include_subcategories_true)
                    )
                }
            }
        }
    }
}
