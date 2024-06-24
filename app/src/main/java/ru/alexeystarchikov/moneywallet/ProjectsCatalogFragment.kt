package ru.alexeystarchikov.moneywallet

import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.catalogs_screen.projects.presentation.ProjectBottomSheet
import ru.alexeystarchikov.moneywallet.catalogs_screen.projects.presentation.ProjectDeleteDialog
import ru.alexeystarchikov.moneywallet.catalogs_screen.projects.presentation.ProjectsCatalogContent
import ru.alexeystarchikov.moneywallet.dialogs.ProjectDialogFragment
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.presentation.dialogs.EditProjectDialog
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel

@AndroidEntryPoint
class ProjectsCatalogFragment : ComposableFragmentBase() {
    private val viewModel: ProjectsViewModel by activityViewModels()

    @Composable
    override fun ComposableContent() {
        val projects by viewModel.projectsTree.collectAsState()
        val extendedProjects = remember(projects) { (listOf(null) + projects).toImmutableList() }

        var newProjectDialog by remember { mutableStateOf(false) }
        if (newProjectDialog) {
            EditProjectDialog(
                n = "",
                d = "",
                p = null,
                projects = extendedProjects,
                onConfirm = { name, description, parent ->
                    viewModel.add(name, description, parent)
                    newProjectDialog = false
                },
                onDismiss = { newProjectDialog = false }
            )
        }

        var project2Edit by remember { mutableStateOf<Project?>(null) }
        if (project2Edit != null) {
            EditProjectDialog(
                n = project2Edit!!.name,
                d = project2Edit!!.description ?: "",
                p = projects.firstOrNull { it.id == project2Edit?.parentId },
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
            ProjectDeleteDialog(name = project2Delete!!.name,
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
                name = selectedProject!!.name,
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
            projects = projects,
            onAddClick = { newProjectDialog = true },
            onLongClick = { selectedProject = it }
        )
    }

    private fun edit(project: Project) {
        lifecycleScope.launch {
            ProjectDialogFragment.edit(parentFragmentManager, project.id)
                .collect { }
        }
    }

    private fun delete(project: Project) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.project_delete_title)
            .setMessage(getString(R.string.project_delete_message, project.name.trim()))
            .setNegativeButton(R.string.dialog_no, null)
            .setPositiveButton(R.string.project_delete_button_yes) { _, _ ->
                viewModel.delete(project)
            }
            .setCancelable(true)
            .show()
    }

    companion object {
        fun newInstance(): ProjectsCatalogFragment =
            ProjectsCatalogFragment()
    }
}
