package ru.alexeystarchikov.moneywallet.catalogs_screen.projects.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.presentation.dialogs.EditProjectDialog
import ru.alexeystarchikov.moneywallet.toImmutableList
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel

@Composable
fun ProjectsCatalogScreen(viewModel: ProjectsViewModel) {
    val uiState by viewModel.uiState.collectAsState(initial = ProjectsViewModel.UiState.EMPTY)
    val extendedProjects = remember(uiState) { (listOf(null) + uiState.projects).toImmutableList() }

    var newProjectDialog by remember { mutableStateOf(false) }
    if (newProjectDialog) {
        EditProjectDialog(
            n = "",
            d = "",
            p = null,
            projects = extendedProjects,
            onConfirm = { name, description, parent ->
                viewModel.add(name, description, parent) {
                    newProjectDialog = false
                }
            },
            onDismiss = { newProjectDialog = false }
        )
    }

    var project2Edit by remember { mutableStateOf<Project?>(null) }
    if (project2Edit != null) {
        EditProjectDialog(
            n = project2Edit!!.name,
            d = project2Edit!!.description ?: "",
            p = uiState.projects.firstOrNull { it.id == project2Edit?.parentId },
            projects = extendedProjects,
            onConfirm = { name, description, parent ->
                viewModel.update(
                    Project(
                        id = project2Edit!!.id,
                        name = name,
                        description = description.ifBlank { null },
                        fullName = if (parent == null) name else parent.fullName + ":" + name,
                        parentId = parent?.id
                    )
                )
                project2Edit = null
            },
            onDismiss = { project2Edit = null }
        )
    }

    var project2Delete by remember { mutableStateOf<Project?>(null) }
    if (project2Delete != null) {
        ProjectDeleteDialog(
            name = project2Delete!!.name.trim(),
            onDismiss = { project2Delete = null },
            onConfirm = {
                viewModel.delete(project2Delete!!)
                project2Delete = null
            }
        )
    }

    var selectedProject by remember { mutableStateOf<Project?>(null) }
    if (selectedProject != null) {
        ProjectBottomSheet(
            name = selectedProject!!.name.trim(),
            onDismiss = { selectedProject = null },
            onEditClick = {
                project2Edit = selectedProject
                selectedProject = null
            },
            onDeleteClick = {
                project2Delete = selectedProject
                selectedProject = null
            }
        )
    }

    ProjectsCatalogContent(
        projects = uiState.projects,
        onAddClick = { newProjectDialog = true },
        onLongClick = { selectedProject = it }
    )
}
