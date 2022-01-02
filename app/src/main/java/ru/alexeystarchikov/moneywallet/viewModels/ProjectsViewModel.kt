package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.LiveData
import androidx.lifecycle.Transformations
import androidx.lifecycle.ViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

class ProjectsViewModel @Inject internal constructor(
    private val mDatabase: MoneyWalletDatabase,
    private val eventBus: EventBus
) : ViewModel() {
    private val mProjectsTree: LiveData<List<Project>>
    private val mProjects: LiveData<List<Project>> = mDatabase.projectDao.allLive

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

    fun projectsTree(): LiveData<List<Project>> {
        return mProjectsTree
    }

    fun projects(): LiveData<MutableList<Project>> {
        return Transformations.map(mProjects) { it.toMutableList() }
    }

    fun add(name: String) {
        val project = Project(name)
        mDatabase.projectDao.add(project)
        eventBus.publish(
            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
            DataChangeNotification("Project", project)
        )
    }

    fun update(project: Project) {
        val sourceProject = mDatabase.projectDao[project.id]
        mDatabase.projectDao.update(project)
        if (sourceProject!!.name != project.name) {
            val parentProject =
                if (project.parentId != null) mDatabase.projectDao[project.parentId] else null
            updateFullNameOnDelete(project, parentProject)
        }
        eventBus.publish(
            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
            DataChangeNotification("Project", project)
        )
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
        eventBus.publish(
            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
            DataChangeNotification("Project", dbProject)
        )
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

    init {
        mProjectsTree = Transformations.map(mProjects) { list: List<Project> ->
            val lst = list.toMutableList()
            val projects = ArrayList<Project>(list.size)
            var i = 0
            while (i < lst.size) {
                val project = lst[i]
                if (project.parentId == null) {
                    lst.remove(project)
                    fillProjects(lst, projects, project, 0)
                } else {
                    ++i
                }
            }
            projects
        }
    }
}
