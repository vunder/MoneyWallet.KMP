package ru.alexeystarchikov.moneywallet.viewModels

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.logical.not
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import ru.alexeystarchikov.moneywallet.dao.pojo.ProjectWithLevel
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

        sut = ProjectsViewModel(
            databaseMock,
            mock(MockMode.autofill),
            mock(MockMode.autofill),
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
}
