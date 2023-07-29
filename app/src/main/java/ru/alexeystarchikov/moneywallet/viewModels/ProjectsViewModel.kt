package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ProjectWithLevel
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ProjectsViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private val query = MutableStateFlow("")

    val projectsTree: Flow<List<Project>>
        get() = query.map { it.trim() }
            .flatMapLatest { query ->
                database.projectDao.getStructured("")
                    .map { it.toMutableList().apply { filterProjects(this, query) } }
            }
            .map { list ->
                list.map {
                    Project(
                        id = it.id,
                        name = String(CharArray(5 * it.level).apply { fill(' ') }) + it.name,
                        parentId = it.parentId,
                        fullName = it.fullName
                    )
                }
            }

    fun setQuery(text: String) =
        query.update { text }

    fun add(name: String) {
        val project = Project(name)
        database.projectDao.add(project)
        GlobalBus.post(DataChangeNotification("Project", project))
    }

    fun update(project: Project) {
        val sourceProject = database.projectDao[project.id]
        database.projectDao.update(project)
        if (sourceProject!!.name != project.name) {
            val parentProject =
                if (project.parentId != null) database.projectDao[project.parentId] else null
            updateFullNameOnDelete(project, parentProject)
        }
        GlobalBus.post(DataChangeNotification("Project", project))
    }

    fun delete(item: Project) {
        val dbProject = database.projectDao[item.id]
        if (dbProject != null) {
            val parent =
                if (dbProject.parentId != null) database.projectDao[dbProject.parentId] else null
            updateFullNameOnDelete(dbProject, parent)
            //Удаляем проект из базы
            database.projectDao.delete(dbProject)
        }
        GlobalBus.post(DataChangeNotification("Project", dbProject))
    }

    private fun updateFullNameOnDelete(project: Project, parentProject: Project?) {
        for (subProject in database.projectDao.getSubProjects(project.id)) {
            val prefix =
                if (parentProject != null) parentProject.fullName + ":" else ""
            subProject.fullName = prefix + subProject.name
            subProject.parentId = parentProject?.id
            database.projectDao.update(subProject)
            updateFullNameOnDelete(subProject, subProject)
        }
    }

    private fun filterProjects(projects: MutableList<ProjectWithLevel>, query: String) {
        if (query.isBlank())
            return

        // Going from the bottom to the top because items will be sorted in a tree:
        // children will always follow right after the parent
        var i = projects.size
        var parentId: UUID? = null
        while (--i >= 0) {
            if (projects[i].name.contains(query, true)) {// Found matching item
                parentId = projects[i].parentId
                while (--i >= 0 && projects[i].level != 0) {// Going up until parent
                    if (projects[i].id == parentId) {
                        parentId = projects[i].parentId
                    } else {
                        projects.removeAt(i)
                    }
                }
            } else {
                projects.removeAt(i)
            }
        }
    }
}
