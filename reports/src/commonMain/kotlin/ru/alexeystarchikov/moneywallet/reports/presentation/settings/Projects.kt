package ru.alexeystarchikov.moneywallet.reports.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import moneywallet.reports.generated.resources.Res
import moneywallet.reports.generated.resources.report_settings_projects_all_not_empty_project
import moneywallet.reports.generated.resources.report_settings_projects_any_project
import moneywallet.reports.generated.resources.report_settings_projects_empty_project
import moneywallet.reports.generated.resources.report_settings_split_projects
import moneywallet.reports.generated.resources.report_settings_split_projects_false
import moneywallet.reports.generated.resources.report_settings_split_projects_true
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

@Composable
fun SplitProjectsSelectDialog(
    value: Boolean,
    onSelect: (Boolean?) -> Unit
) = SplitSelectDialog(
    title = stringResource(Res.string.report_settings_split_projects),
    rootsOnlyText = stringResource(Res.string.report_settings_split_projects_false),
    treeText = stringResource(Res.string.report_settings_split_projects_true),
    value = value,
    onSelect = onSelect
)
