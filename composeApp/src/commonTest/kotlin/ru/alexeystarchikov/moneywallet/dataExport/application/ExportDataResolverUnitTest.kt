package ru.alexeystarchikov.moneywallet.dataExport.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import dev.mokkery.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import ru.alexeystarchikov.moneywallet.dao.ReceiverDao
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CategoryRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.ProjectRepository
import ru.alexeystarchikov.moneywallet.dataExport.ExportDataResolver
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class ExportDataResolverUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var projectDaoMock: ProjectDao
    private lateinit var categoryDaoMock: CategoryDao
    private lateinit var receiverDaoMock: ReceiverDao
    private lateinit var databaseMock: IMoneyWalletDatabase

    private val account1Id = Uuid.random()
    private val account2Id = Uuid.random()
    private val account3Id = Uuid.random()

    @BeforeTest
    fun setup() {
        accountDaoMock = mock<AccountDao> {
            every { all } returns flowOf(
                listOf(
                    Account(id = account1Id, name = "Account1"),
                    Account(id = account2Id, name = "Some account"),
                    Account(id = account3Id, name = "Other"),
                )
            )
        }
        projectDaoMock = mock<ProjectDao> {
            every { all } returns flowOf(emptyList())
        }
        categoryDaoMock = mock<CategoryDao> {
            every { all } returns flowOf(emptyList())
        }
        receiverDaoMock = mock<ReceiverDao> {
            every { all } returns flowOf(emptyList())
        }

        databaseMock = mock<IMoneyWalletDatabase> {
            every { accountDao } returns accountDaoMock
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { projectDao } returns projectDaoMock
            every { projectRepo } returns ProjectRepository(projectDaoMock)
            every { categoryDao } returns categoryDaoMock
            every { categoryRepo } returns CategoryRepository(categoryDaoMock)
            every { receiverDao } returns receiverDaoMock
        }
    }

    @Test
    fun `create should get database data`() = runTest {
        ExportDataResolver.create(databaseMock)

        verify {
            accountDaoMock.all
            projectDaoMock.all
            categoryDaoMock.all
            receiverDaoMock.all
        }
    }

    @Test
    fun `resolveAccount should resolve existing account`() = runTest {
        val sut = ExportDataResolver.create(databaseMock)

        assertEquals("Other", sut.resolveAccount(account3Id))
    }

    @Test
    fun `resolveAccount should resolve not existing account`() = runTest {
        val sut = ExportDataResolver.create(databaseMock)
        val accountId = Uuid.random()

        assertEquals("(account with id $accountId does not exists)", sut.resolveAccount(accountId))
    }

    @Test
    fun `resolveProject should be empty for null project`() = runTest {
        val sut = ExportDataResolver.create(databaseMock)

        assertEquals("", sut.resolveProject(null))
    }

    @Test
    fun `resolveProject should resolve existing project`() = runTest {
        val project1Id = Uuid.random()
        val project2Id = Uuid.random()
        every { projectDaoMock.all } returns flowOf(
            listOf(
                Project(id = project1Id, fullName = "P1"),
                Project(id = project2Id, fullName = "P2")
            )
        )
        val sut = ExportDataResolver.create(databaseMock)

        assertEquals("P2", sut.resolveProject(project2Id))
    }

    @Test
    fun `resolveProject should resolve not existing project`() = runTest {
        every { projectDaoMock.all } returns flowOf(
            listOf(
                Project(id = Uuid.random(), fullName = "Foo")
            )
        )
        val sut = ExportDataResolver.create(databaseMock)
        val id = Uuid.random()

        assertEquals("(project with id $id does not exists)", sut.resolveProject(id))
    }

    @Test
    fun `resolveCategory should be empty when category is null`() = runTest {
        val sut = ExportDataResolver.create(databaseMock)

        assertEquals("", sut.resolveCategory(null))
    }

    @Test
    fun `resolveCategory should resolve category fullname for category`() = runTest {
        val category1Id = Uuid.random()
        val category2Id = Uuid.random()
        every { categoryDaoMock.all } returns flowOf(
            listOf(
                Category(id = category1Id, name = "My Category", fullName = "Root:My Category"),
                Category(id = category2Id, name = "Ctg", fullName = "Ctg")
            )
        )
        val sut = ExportDataResolver.create(databaseMock)

        assertEquals("Root:My Category", sut.resolveCategory(category1Id))
    }

    @Test
    fun `resolveCategory should not existing category`() = runTest {
        val categoryId = Uuid.random()
        every { categoryDaoMock.all } returns flowOf(
            listOf(
                Category(id = Uuid.random(), name = "My Category", fullName = "Root:My Category")
            )
        )
        val sut = ExportDataResolver.create(databaseMock)

        assertEquals("(category with id $categoryId does not exists)", sut.resolveCategory(categoryId))
    }



    @Test
    fun `resolveReceiver should be empty for null project`() = runTest {
        val sut = ExportDataResolver.create(databaseMock)

        assertEquals("", sut.resolveReceiver(null))
    }

    @Test
    fun `resolveReceiver should resolve existing project`() = runTest {
        val receiver1Id = Uuid.random()
        val receiver2Id = Uuid.random()
        every { receiverDaoMock.all } returns flowOf(
            listOf(
                Receiver(id = receiver1Id, name = "R1", fullName = "R1"),
                Receiver(id = receiver2Id, name = "R2", fullName = "R1:R2")
            )
        )
        val sut = ExportDataResolver.create(databaseMock)

        assertEquals("R1", sut.resolveReceiver(receiver1Id))
        assertEquals("R1:R2", sut.resolveReceiver(receiver2Id))
    }

    @Test
    fun `resolveReceiver should resolve not existing project`() = runTest {
        every { receiverDaoMock.all } returns flowOf(
            listOf(
                Receiver(id = Uuid.random(), name = "Foo")
            )
        )
        val sut = ExportDataResolver.create(databaseMock)
        val id = Uuid.random()

        assertEquals("(receiver with id $id does not exists)", sut.resolveReceiver(id))
    }
}