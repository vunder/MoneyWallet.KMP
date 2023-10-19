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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import kotlin.math.max
import kotlin.math.min

@Composable
fun getReportProjectsSettingsValue(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    val projects = configuration.projects
    val includeEmpty = configuration.considerEmptyProject()
    return if (projects == null) {
        stringResource(
            if (includeEmpty)
                R.string.report_settings_projects_any_project
            else
                R.string.report_settings_projects_all_not_empty_project
        )
    } else {
        val projectNames = ArrayList<String>()
        if (includeEmpty) {
            projectNames.add(stringResource(R.string.report_settings_projects_empty_project))
        }
        projectNames.addAll(projects.mapNotNull { database.projectDao[it]?.name })
        var idx = min(3, projectNames.size - if (includeEmpty) 1 else 0)
        idx = max(0, idx)
        var value = projectNames.subList(0, idx).joinToString(", ")
        if (projects.size > min(if (includeEmpty) 2 else 3, projects.size)) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportAtLeastOneProjectSettingsValue(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    val projects = configuration.projects
    return if (projects == null) {
        stringResource(R.string.report_settings_projects_all_not_empty_project)
    } else {
        var value =
            projects.map { database.projectDao[it] }.mapNotNull { it?.name }.take(3)
                .joinToString(", ")
        if (projects.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportSplitProjectsSettingsValue(value: Boolean): String =
    stringResource(if (value) R.string.report_settings_split_projects_true else R.string.report_settings_split_projects_false)

@Composable
fun SplitProjectsSelectDialog(
    value: Boolean,
    onSelect: (Boolean?) -> Unit
) {
    Dialog(onDismissRequest = { onSelect(null) }) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(id = R.string.report_settings_split_projects)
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
                        text = stringResource(id = R.string.report_settings_split_projects_false)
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
                        text = stringResource(id = R.string.report_settings_split_projects_true)
                    )
                }
            }
        }
    }
}
