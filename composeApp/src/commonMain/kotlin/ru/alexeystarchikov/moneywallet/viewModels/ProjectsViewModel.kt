package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ProjectWithLevel
import ru.alexeystarchikov.moneywallet.helpers.SearchErrorHandler
import ru.alexeystarchikov.moneywallet.helpers.buildFtsQuery
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

class ProjectsViewModel(
    private val database: IMoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    crashLogger: CrashLogger
) : ViewModel() {
    data class UiState(
        val projects: ImmutableList<Project>,
        val lastUsedProjectId: Uuid?,
        val activateProjectSearch: Boolean
    ) {
        companion object {
            val EMPTY = UiState(persistentListOf(), null, false)
        }
    }

    private val query = MutableStateFlow("")
    private val searchErrorHandler = SearchErrorHandler(crashLogger, "ProjectsViewModel.projectsTree")

    @OptIn(ExperimentalCoroutinesApi::class)
    val projectsTree = query.map { it.trim() }
        .flatMapLatest { q ->
            val fts = buildFtsQuery(q)
            if (fts == null) {
                database.projectDao.getStructured()
            } else {
                combine(
                    database.projectDao.getStructured(),
                    with(searchErrorHandler) {
                        database.projectDao.query(fts).catchSearchErrors(emptyList())
                    }
                ) { structured, matches ->
                    val matchingIds = matches.map { it.id }.toSet()
                    filterProjectsByIds(structured, matchingIds)
                }
            }
        }
        .map { list ->
            list.map {
                Project(
                    id = it.id,
                    name = CharArray(5 * it.level) { ' ' }.concatToString() + it.name,
                    parentId = it.parentId,
                    fullName = it.fullName
                )
            }.toImmutableList()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())

    fun setQuery(text: String) =
        query.update { text }

    fun add(name: String, description: String, parent: Project?, onAdded: (Project) -> Unit) =
        viewModelScope.launch(Dispatchers.IO) {
            val project = Project(name, parent)
            project.id = Uuid.new()
            project.description = description.trim().ifBlank { null }
            database.projectDao.add(project)
            GlobalBus.post(DataChangeNotification("Project", project))
            withContext(Dispatchers.Main) {
                onAdded(project)
            }
        }

    fun update(project: Project) = viewModelScope.launch(Dispatchers.IO) {
        val sourceProject = database.projectDao.get(project.id)
        database.projectDao.update(project)
        if (sourceProject!!.name != project.name) {
            updateFullNameOnUpdate(project)
        }
        GlobalBus.post(DataChangeNotification("Project", project))
    }

    fun delete(item: Project) = viewModelScope.launch(Dispatchers.IO) {
        val dbProject = database.projectDao.get(item.id)
        if (dbProject != null) {
            val parent =
                if (dbProject.parentId != null)
                    database.projectDao.get(dbProject.parentId)
                else
                    null
            updateFullNameOnDelete(dbProject, parent)
            // Удаляем проект из базы
            database.projectDao.delete(dbProject)
        }
        GlobalBus.post(DataChangeNotification("Project", dbProject))
    }

    fun setLastUsedProjectId(value: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setLastUsedProjectId(value)
    }

    private suspend fun updateFullNameOnUpdate(project: Project) {
        for (subProject in database.projectDao.getSubProjects(project.id)) {
            val prefix = project.fullName + ":"
            subProject.fullName = prefix + subProject.name
            database.projectDao.update(subProject)
            updateFullNameOnUpdate(subProject)
        }
    }

    private suspend fun updateFullNameOnDelete(project: Project, parentProject: Project?) {
        for (subProject in database.projectDao.getSubProjects(project.id)) {
            val prefix =
                if (parentProject != null) parentProject.fullName + ":" else ""
            subProject.fullName = prefix + subProject.name
            subProject.parentId = parentProject?.id
            database.projectDao.update(subProject)
            updateFullNameOnDelete(subProject, subProject)
        }
    }

    private fun filterProjectsByIds(
        projects: List<ProjectWithLevel>,
        ids: Set<Uuid>
    ): List<ProjectWithLevel> {
        val result = mutableListOf<ProjectWithLevel>()
        for (match in projects.filter { it.id in ids }) {
            result.add(match)
            var parentId = match.parentId
            while (parentId != null) {
                val p = projects.find { it.id == parentId }
                p?.let { result.add(it) }
                parentId = p?.parentId
            }
        }
        return result.distinctBy { it.id }.sortedBy { it.fullName }
    }

    val uiState = combine(
        projectsTree,
        preferenceAccessor.lastUsedProjectIdFlow,
        transactionPreferenceAccessor.activateProjectSearchFlow
    ) { projects, lastUsedProjectId, activateProjectSearch ->
        UiState(projects, lastUsedProjectId, activateProjectSearch)
    }
}
