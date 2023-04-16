package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.map
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

@HiltViewModel
class ProjectsViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase
) : ViewModel() {
    private val query = MutableStateFlow("")

    val projects: Flow<List<Project>>
        get() = query
            .flatMapMerge {
                if (it.isBlank())
                    mDatabase.projectRepo.all
                else
                    mDatabase.projectDao.getAllFlow(it)
            }

    val projectsTree: Flow<List<Project>>
        get() = projects
            .map { it.toMutableList() }
            .map { list ->
                val projects = ArrayList<Project>(list.size)
                var i = 0
                while (i < list.size) {
                    val project = list[i]
                    if (project.parentId == null) {
                        list.remove(project)
                        fillProjects(list, projects, project, 0)
                        i = 0
                    } else {
                        ++i
                    }
                }
                projects
            }

    suspend fun setQuery(text: String) {
        query.emit(text)
    }

    private fun fillProjects(
        source: MutableList<Project>,
        dest: MutableList<Project>,
        parent: Project,
        level: Int
    ) {
        val prefix = CharArray(5 * level)
        Arrays.fill(prefix, ' ')
        val newProject = Project(String(prefix) + parent.name)
        newProject.id = parent.id
        newProject.parentId = parent.parentId
        dest.add(newProject)
        var i = 0
        while (i < source.size) {
            val project = source[i]
            if (project.parentId == parent.id) {
                source.remove(project)
                fillProjects(source, dest, project, level + 1)
            } else {
                ++i
            }
        }
    }

    fun add(name: String) {
        val project = Project(name)
        mDatabase.projectDao.add(project)
        GlobalBus.post(DataChangeNotification("Project", project))
    }

    fun update(project: Project) {
        val sourceProject = mDatabase.projectDao[project.id]
        mDatabase.projectDao.update(project)
        if (sourceProject!!.name != project.name) {
            val parentProject =
                if (project.parentId != null) mDatabase.projectDao[project.parentId] else null
            updateFullNameOnDelete(project, parentProject)
        }
        GlobalBus.post(DataChangeNotification("Project", project))
    }

    fun delete(item: Project) {
        val dbProject = mDatabase.projectDao[item.id]
        if (dbProject != null) {
            val parent =
                if (dbProject.parentId != null) mDatabase.projectDao[dbProject.parentId] else null
            updateFullNameOnDelete(dbProject, parent)
            //Удаляем проект из базы
            mDatabase.projectDao.delete(dbProject)
        }
        GlobalBus.post(DataChangeNotification("Project", dbProject))
    }

    private fun updateFullNameOnDelete(project: Project, parentProject: Project?) {
        for (subProject in mDatabase.projectDao.getSubProjects(project.id)) {
            val prefix =
                if (parentProject != null) parentProject.fullName + ":" else ""
            subProject.fullName = prefix + subProject.name
            subProject.parentId = parentProject?.id
            mDatabase.projectDao.update(subProject)
            updateFullNameOnDelete(subProject, subProject)
        }
    }
}
