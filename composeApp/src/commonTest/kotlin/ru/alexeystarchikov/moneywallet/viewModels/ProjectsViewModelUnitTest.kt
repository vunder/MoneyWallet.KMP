package ru.alexeystarchikov.moneywallet.viewModels

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.logical.not
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import ru.alexeystarchikov.moneywallet.dao.pojo.ProjectWithLevel
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Project
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectsViewModelUnitTest {
    private val structuredFlow = MutableSharedFlow<List<ProjectWithLevel>>(1)
    private lateinit var projectDaoMock: ProjectDao
    private lateinit var preferenceAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPreferenceAccessorMock: TransactionPreferenceAccessor
    private val lastUsedProjectId = MutableStateFlow<Uuid?>(null)
    private val activateProjectSearch = MutableStateFlow(false)

    private lateinit var sut: ProjectsViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        projectDaoMock = mock(MockMode.autofill) {
            every { getStructured() } returns structuredFlow
        }

        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { projectDao } returns projectDaoMock
        }

        preferenceAccessorMock = mock(MockMode.autofill) {
            every { lastUsedProjectIdFlow } returns lastUsedProjectId
        }
        transactionPreferenceAccessorMock = mock(MockMode.autofill) {
            every { activateProjectSearchFlow } returns activateProjectSearch
        }

        sut = ProjectsViewModel(
            databaseMock,
            preferenceAccessorMock,
            transactionPreferenceAccessorMock,
            mock<CrashLogger>(MockMode.autofill)
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `add should add null description when its empty`() = runTest {
        sut.add(
            name = "foo",
            description = "",
            parent = null,
            onAdded = {}
        ).join()

        verifySuspend { projectDaoMock.add(matches { it.description == null }) }
    }

    @Test
    fun `add should add null description when its blank`() = runTest {
        sut.add(
            name = "foo",
            description = " ",
            parent = null,
            onAdded = {}
        ).join()

        verifySuspend { projectDaoMock.add(matches { it.description == null }) }
    }

    @Test
    fun `add should call onAdded`() = runTest {
        var called = false
        sut.add(
            name = "foo",
            description = "",
            parent = null,
            onAdded = { called = true }
        ).join()

        assertTrue(called)
    }

    @Test
    fun `add should add project with parent id and parent fullName`() = runTest {
        val parent = Project(name = "root").apply {
            id = Uuid.random()
            fullName = "root"
        }

        sut.add("child", "", parent, onAdded = {}).join()

        verifySuspend {
            projectDaoMock.add(matches { it.parentId == parent.id && it.fullName == "root:child" })
        }
    }

    @Test
    fun `delete should not write to dao when project has no db entity`() = runTest {
        everySuspend { projectDaoMock.get(any<Uuid>()) } returns null

        sut.delete(Project(name = "ghost").apply { id = Uuid.random() }).join()

        verifySuspend(VerifyMode.not) { projectDaoMock.delete(any()) }
        verifySuspend(VerifyMode.not) { projectDaoMock.update(any()) }
    }

    @Test
    fun `update should update fullname for subprojects when changing name`() = runTest {
        val project1 = Project(name = "root").apply {
            id = Uuid.random()
        }
        val project2 = Project(name = "child", project1).apply {
            id = Uuid.random()
        }
        val project31 = Project(name = "grandchild1", project2).apply {
            id = Uuid.random()
        }
        val project32 = Project(name = "grandchild2", project2).apply {
            id = Uuid.random()
        }
        everySuspend { projectDaoMock.get(project1.id) } returns project1
        everySuspend { projectDaoMock.get(project2.id) } returns project2
        everySuspend { projectDaoMock.get(project31.id) } returns project31
        everySuspend { projectDaoMock.get(project32.id) } returns project32
        everySuspend { projectDaoMock.getSubProjects(project2.id) } returns listOf(
            project31,
            project32
        )
        everySuspend { projectDaoMock.getSubProjects(not(project2.id)) } returns emptyList()

        sut.update(
            Project(
                id = project2.id,
                name = "new-child",
                fullName = "root:new-child",
                parentId = project1.id
            )
        ).join()

        verifySuspend { projectDaoMock.update(matches { it.id == project2.id && it.fullName == "root:new-child" && it.parentId == project1.id }) }
        verifySuspend { projectDaoMock.update(matches { it.id == project31.id && it.fullName == "root:new-child:grandchild1" && it.parentId == project2.id }) }
        verifySuspend { projectDaoMock.update(matches { it.id == project32.id && it.fullName == "root:new-child:grandchild2" && it.parentId == project2.id }) }
    }

    @Test
    fun `delete should update fullname for subprojects`() = runTest {
        val project1 = Project(name = "root").apply {
            id = Uuid.random()
        }
        val project2 = Project(name = "child", project1).apply {
            id = Uuid.random()
        }
        val project31 = Project(name = "grandchild1", project2).apply {
            id = Uuid.random()
        }
        val project32 = Project(name = "grandchild2", project2).apply {
            id = Uuid.random()
        }
        everySuspend { projectDaoMock.get(project1.id) } returns project1
        everySuspend { projectDaoMock.get(project2.id) } returns project2
        everySuspend { projectDaoMock.get(project31.id) } returns project31
        everySuspend { projectDaoMock.get(project32.id) } returns project32
        everySuspend { projectDaoMock.getSubProjects(project2.id) } returns listOf(
            project31,
            project32
        )
        everySuspend { projectDaoMock.getSubProjects(not(project2.id)) } returns emptyList()

        sut.delete(project2).join()

        verifySuspend { projectDaoMock.update(matches { it.id == project31.id && it.fullName == "root:grandchild1" && it.parentId == project1.id }) }
        verifySuspend { projectDaoMock.update(matches { it.id == project32.id && it.fullName == "root:grandchild2" && it.parentId == project1.id }) }
    }

    @Test
    fun `projectsTree should form projects with paddings according to level`() = runTest {
        structuredFlow.emit(
            listOf(
                ProjectWithLevel(name = "C1", level = 0),
                ProjectWithLevel(name = "C2", level = 1),
                ProjectWithLevel(name = "C3", level = 2)
            )
        )

        val result = sut.projectsTree.first()

        assertEquals("C1", result[0].name)
        assertEquals("     C2", result[1].name)
        assertEquals("          C3", result[2].name)
    }

    @Test
    fun `setLastUsedProjectId should save id in preferences`() = runTest {
        val id = Uuid.random()
        everySuspend { preferenceAccessorMock.setLastUsedProjectId(any()) } returns Unit

        sut.setLastUsedProjectId(id).join()

        verifySuspend { preferenceAccessorMock.setLastUsedProjectId(id) }
    }

    @Test
    fun `projectsTree should keep matching projects with their ancestors`() = runTest {
        val root = ProjectWithLevel(id = Uuid.random(), name = "root", level = 0, fullName = "root")
        val child = ProjectWithLevel(id = Uuid.random(), name = "child", level = 1, fullName = "root:child", parentId = root.id)
        val other = ProjectWithLevel(id = Uuid.random(), name = "other", level = 0, fullName = "other")
        everySuspend { projectDaoMock.query(any()) } returns flowOf(listOf(Project(name = "child").apply { id = child.id }))
        structuredFlow.emit(listOf(root, child, other))

        sut.setQuery("child")
        val result = sut.projectsTree.first()

        assertEquals(listOf(root.id, child.id), result.map { it.id })
    }

    @Test
    fun `uiState should combine projects with last used project id and search flag`() = runTest {
        val id = Uuid.random()
        structuredFlow.emit(listOf(ProjectWithLevel(name = "C1", level = 0)))
        lastUsedProjectId.value = id
        activateProjectSearch.value = true

        val result = sut.uiState.first()

        assertEquals(1, result.projects.size)
        assertEquals(id, result.lastUsedProjectId)
        assertTrue(result.activateProjectSearch)
    }
}
