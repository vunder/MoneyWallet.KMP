package ru.alexeystarchikov.moneywallet.ViewModels

import androidx.lifecycle.LiveData
import androidx.lifecycle.Transformations
import androidx.lifecycle.ViewModel
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.IntegerUtils.valueChanged
import ru.alexeystarchikov.moneywallet.StringUtils.textChanged
import ru.alexeystarchikov.moneywallet.models.Project
import java.util.*
import javax.inject.Inject

class ProjectsViewModel @Inject internal constructor(private val mDatabase: MoneyWalletDatabase) : ViewModel() {
    private val mProjectsTree: LiveData<MutableList<Project?>>
    private val mProjects: LiveData<List<Project>> = mDatabase.projectDao.all

    private fun fillProjects(source: MutableList<Project>, dest: MutableList<Project?>, parent: Project, level: Int) {
        val prefix = CharArray(5 * level)
        Arrays.fill(prefix, ' ')
        val newProject = Project(String(prefix) + parent.name)
        newProject.id = parent.id
        newProject.parentId = parent.parentId
        dest.add(newProject)
        var i = 0
        while (i < source.size) {
            val project = source[i]
            if (!valueChanged(project.parentId, parent.id)) {
                source.remove(project)
                fillProjects(source, dest, project, level + 1)
            } else {
                ++i
            }
        }
    }

    fun projectsTree(): LiveData<MutableList<Project?>> {
        return mProjectsTree
    }

    fun projects(): LiveData<MutableList<Project>> {
        return Transformations.map(mProjects) { it.toMutableList() }
    }

    fun add(name: String) {
        mDatabase.projectDao.add(Project(name))
    }

    fun update(project: Project) {
        val sourceProject = mDatabase.projectDao[project.id]
        mDatabase.projectDao.update(project)
        if (textChanged(sourceProject!!.name, project.name)) {
            val parentProject = if (project.parentId != null) mDatabase.projectDao[project.parentId] else null
            updateFullNameOnDelete(project, parentProject)
        }
    }

    fun delete(item: Project) {
        val dbProject = mDatabase.projectDao[item.id]
        if (dbProject != null) {
            val parent = if (dbProject.parentId != null) mDatabase.projectDao[dbProject.parentId] else null
            updateFullNameOnDelete(dbProject, parent)
            //Удаляем проект из базы
            mDatabase.projectDao.delete(dbProject)
        }
    }

    private fun updateFullNameOnDelete(project: Project, parentProject: Project?) {
        for (subProject in mDatabase.projectDao.getSubProjects(project.id)) {
            val prefix = if (parentProject != null) parentProject.fullName + ":" else project.fullName + ":"
            subProject.fullName = prefix + subProject.name
            mDatabase.projectDao.update(subProject)
            updateFullNameOnDelete(subProject, subProject)
        }
    }

    init {
        mProjectsTree = Transformations.map(mProjects) { list: List<Project> ->
            val lst = list.toMutableList()
            val projects: MutableList<Project?> = ArrayList(list.size)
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
