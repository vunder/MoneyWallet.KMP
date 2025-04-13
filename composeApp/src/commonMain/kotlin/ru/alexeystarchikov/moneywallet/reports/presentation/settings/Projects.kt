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
import moneywallet.composeapp.generated.resources.report_settings_projects_all_not_empty_project
import moneywallet.composeapp.generated.resources.report_settings_projects_any_project
import moneywallet.composeapp.generated.resources.report_settings_projects_empty_project
import moneywallet.composeapp.generated.resources.report_settings_split_projects
import moneywallet.composeapp.generated.resources.report_settings_split_projects_false
import moneywallet.composeapp.generated.resources.report_settings_split_projects_true
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel

@Composable
fun getReportProjectsSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val projects by viewModel.projects.collectAsState(initial = null)
    val includeEmpty by viewModel.considerEmptyProject.collectAsState(initial = false)
    return if (projects == null) {
        stringResource(
            if (includeEmpty)
                Res.string.report_settings_projects_any_project
            else
                Res.string.report_settings_projects_all_not_empty_project
        )
    } else {
        val projectNames = ArrayList<String>()
        if (includeEmpty) {
            projectNames.add(stringResource(Res.string.report_settings_projects_empty_project))
        }
        val allProjects by viewModel.allProjects.collectAsState(initial = emptyList())
        projectNames.addAll(allProjects.filter { projects?.contains(it.id) == true }
            .map { it.name })
        val idx = projectNames.size.coerceIn(0, 3)
        var value = projectNames.subList(0, idx).joinToString(", ")
        if (projectNames.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportAtLeastOneProjectSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val projects by viewModel.projects.collectAsState(initial = null)
    return if (projects == null) {
        stringResource(Res.string.report_settings_projects_all_not_empty_project)
    } else {
        val allProjects by viewModel.allProjects.collectAsState(initial = emptyList())
        var value = allProjects
            .filter { projects?.contains(it.id) == true }
            .map { it.name }
            .take(3)
            .joinToString(", ")
        if (projects!!.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportSplitProjectsSettingsValue(value: State<Boolean>): String =
    stringResource(
        if (value.value)
            Res.string.report_settings_split_projects_true
        else
            Res.string.report_settings_split_projects_false
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitProjectsSelectDialog(
    value: Boolean,
    onSelect: (Boolean?) -> Unit
) {
    BasicAlertDialog(onDismissRequest = { onSelect(null) }) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(Res.string.report_settings_split_projects)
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
                        text = stringResource(Res.string.report_settings_split_projects_false)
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
                        text = stringResource(Res.string.report_settings_split_projects_true)
                    )
                }
            }
        }
    }
}