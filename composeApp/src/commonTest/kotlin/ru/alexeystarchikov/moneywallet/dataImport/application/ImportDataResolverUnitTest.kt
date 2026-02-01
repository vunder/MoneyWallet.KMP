package ru.alexeystarchikov.moneywallet.dataImport.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matches
import dev.mokkery.matcher.matching
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verifySuspend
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
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class ImportDataResolverUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var categoryDaoMock: CategoryDao
    private lateinit var receiverDaoMock: ReceiverDao
    private lateinit var projectDaoMock: ProjectDao
    private lateinit var databaseMock: IMoneyWalletDatabase

    private val root1Id = Uuid.random()
    private val root2Id = Uuid.random()
    private val root1Cat1Id = Uuid.random()
    private val root1Cat1Cat11Id = Uuid.random()

    @BeforeTest
    fun setup() {
        accountDaoMock = mock<AccountDao> {
            every { all } returns flowOf(emptyList())
        }
        categoryDaoMock = mock<CategoryDao> {
            every { all } returns flowOf(
                listOf(
                    Category(
                        id = root1Id,
                        parentId = null,
                        name = "Root1"
                    ),
                    Category(
                        id = root2Id,
                        parentId = null,
                        name = "Root2"
                    ),
                    Category(
                        id = root1Cat1Id,
                        parentId = root1Id,
                        name = "Cat1"
                    ),
                    Category(
                        id = root1Cat1Cat11Id,
                        parentId = root1Cat1Id,
                        name = "Cat11"
                    )
                )
            )
            everySuspend { add(any<Category>()) } returns Unit
        }
        receiverDaoMock = mock {
            every { all } returns flowOf(
                listOf(
                    Receiver(
                        id = root1Id,
                        name = "Receiver"
                    ),
                    Receiver(
                        id = root2Id,
                        name = "Other receiver"
                    )
                )
            )
            everySuspend { add(any<Receiver>()) } returns Unit
        }

        projectDaoMock = mock {
            every { all } returns flowOf(
                listOf(
                    Project(
                        id = root1Id,
                        parentId = null,
                        name = "Root1",
                        fullName = "Root1"
                    ),
                    Project(
                        id = root2Id,
                        parentId = null,
                        name = "Root2",
                        fullName = "Root2"
                    ),
                    Project(
                        id = root1Cat1Id,
                        parentId = root1Id,
                        name = "Cat1",
                        fullName = "Root1:Cat1"
                    ),
                    Project(
                        id = root1Cat1Cat11Id,
                        parentId = root1Cat1Id,
                        name = "Cat11",
                        fullName = "Root1:Cat1:Cat11"
                    )
                )
            )
            everySuspend { add(any<Project>()) } returns Unit
        }

        databaseMock = mock<IMoneyWalletDatabase> {
            every { accountDao } returns accountDaoMock
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { categoryDao } returns categoryDaoMock
            every { categoryRepo } returns CategoryRepository(categoryDaoMock)
            every { receiverDao } returns receiverDaoMock
            every { projectDao } returns projectDaoMock
            every { projectRepo } returns ProjectRepository(projectDaoMock)
        }
    }

    @Test
    fun `create should get data from`() = runTest {
        ImportDataResolver.create(databaseMock)

        verify {
            accountDaoMock.all
            categoryDaoMock.all
            receiverDaoMock.all
            projectDaoMock.all
        }
    }

    @Test
    fun `resolveAccountId should be null when name is null`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)
        assertNull(sut.resolveAccountId(null))
    }

    @Test
    fun `resolveAccountId should be account not found`() = runTest {
        every { accountDaoMock.all } returns flowOf(
            listOf(
                Account(id = Uuid.random(), name = "Account1"),
                Account(id = Uuid.random(), name = "Other"),
            )
        )
        val sut = ImportDataResolver.create(databaseMock)
        assertNull(sut.resolveAccountId("123"))
    }

    @Test
    fun `resolveAccountId should resolve account name`() = runTest {
        val id1 = Uuid.random()
        val id2 = Uuid.random()
        val id3 = Uuid.random()
        every { accountDaoMock.all } returns flowOf(
            listOf(
                Account(id = id1, name = "Account1"),
                Account(id = id2, name = "Some account"),
                Account(id = id3, name = "Other"),
            )
        )
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(id2, sut.resolveAccountId("Some account"))
    }

    @Test
    fun `resolveAccountId should resolve account name case-insensitive in lower case`() = runTest {
        val id1 = Uuid.random()
        val id2 = Uuid.random()
        val id3 = Uuid.random()
        every { accountDaoMock.all } returns flowOf(
            listOf(
                Account(id = id1, name = "Account1"),
                Account(id = id2, name = "Some account"),
                Account(id = id3, name = "Other"),
            )
        )
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(id2, sut.resolveAccountId("some account"))
    }

    @Test
    fun `resolveAccountId should resolve account name case-insensitive in upper case`() = runTest {
        val id1 = Uuid.random()
        val id2 = Uuid.random()
        val id3 = Uuid.random()
        every { accountDaoMock.all } returns flowOf(
            listOf(
                Account(id = id1, name = "Account1"),
                Account(id = id2, name = "Some account"),
                Account(id = id3, name = "Other"),
            )
        )
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(id2, sut.resolveAccountId("SOME ACCOUNT"))
    }

    @Test
    fun `resolveCategoryId should be null is name is null`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertNull(sut.resolveCategoryId(null, BigDecimal.ZERO, databaseMock))
    }

    @Test
    fun `resolveCategoryId should be null is name is empty`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertNull(sut.resolveCategoryId("", BigDecimal.ZERO, databaseMock))
    }

    @Test
    fun `resolveCategoryId should be null is name is blank`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertNull(sut.resolveCategoryId(" \t", BigDecimal.ZERO, databaseMock))
    }

    @Test
    fun `resolveCategoryId should find root category`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(root2Id, sut.resolveCategoryId("Root2", BigDecimal.ZERO, databaseMock))
    }

    @Test
    fun `resolveCategoryId should find root category case-insensitive lower-case`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(root2Id, sut.resolveCategoryId("root2", BigDecimal.ZERO, databaseMock))
    }

    @Test
    fun `resolveCategoryId should find root category case-insensitive upper-case`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(root2Id, sut.resolveCategoryId("ROOT2", BigDecimal.ZERO, databaseMock))
    }

    @Test
    fun `resolveCategoryId should find 1st level category`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(
            root1Cat1Id,
            sut.resolveCategoryId("Root1:CAT1", BigDecimal.ZERO, databaseMock)
        )
    }

    @Test
    fun `resolveCategoryId should find 2nd level category`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(
            root1Cat1Cat11Id,
            sut.resolveCategoryId("Root1:Cat1:cat11", BigDecimal.ZERO, databaseMock)
        )
    }

    @Test
    fun `resolveCategoryId should add missing root income category`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        sut.resolveCategoryId("Root", BigDecimal.ONE, databaseMock)

        verifySuspend { categoryDaoMock.add(matching<Category> { it.name == "Root" && it.isIncome }) }
    }

    @Test
    fun `resolveCategoryId should add missing root expense category with zero`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        sut.resolveCategoryId("Root", BigDecimal.ZERO, databaseMock)

        verifySuspend { categoryDaoMock.add(matching<Category> { it.name == "Root" && !it.isIncome }) }
    }

    @Test
    fun `resolveCategoryId should add missing root expense category`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        sut.resolveCategoryId("Root", BigDecimal.TEN.negate(), databaseMock)

        verifySuspend { categoryDaoMock.add(matching<Category> { it.name == "Root" && !it.isIncome }) }
    }

    @Test
    fun `resolveCategoryId should add missing sub-category`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        sut.resolveCategoryId("Root2:My category", BigDecimal.ONE, databaseMock)

        verifySuspend { categoryDaoMock.add(matching<Category> { it.name == "My category" && it.isIncome && it.parentId == root2Id }) }
    }

    @Test
    fun `resolveReceiverId should be null when name is null`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertNull(sut.resolveReceiverId(null, databaseMock))
    }

    @Test
    fun `resolveReceiverId should be null when name is blank`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertNull(sut.resolveReceiverId(" \t", databaseMock))
    }

    @Test
    fun `resolveReceiverId should return receiver id by name`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(root2Id, sut.resolveReceiverId("Other receiver", databaseMock))
    }

    @Test
    fun `resolveReceiverId should return receiver id by name case insensitive`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(root1Id, sut.resolveReceiverId("ReCeiVER", databaseMock))
    }

    @Test
    fun `resolveReceiverId should add unknown receiver`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        sut.resolveReceiverId("foo", databaseMock)

        verifySuspend { receiverDaoMock.add(matches { it.name == "foo" }) }
    }

    @Test
    fun `resolveProjectId should be null is name is null`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertNull(sut.resolveProjectId(null, databaseMock))
    }

    @Test
    fun `resolveProjectId should be null is name is empty`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertNull(sut.resolveProjectId("", databaseMock))
    }

    @Test
    fun `resolveProjectId should be null is name is blank`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertNull(sut.resolveProjectId(" \t", databaseMock))
    }

    @Test
    fun `resolveProjectId should find root project`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(root2Id, sut.resolveProjectId("Root2", databaseMock))
    }

    @Test
    fun `resolveProjectId should find root project case-insensitive lower-case`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(root2Id, sut.resolveProjectId("root2", databaseMock))
    }

    @Test
    fun `resolveProjectId should find root project case-insensitive upper-case`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(root2Id, sut.resolveProjectId("ROOT2", databaseMock))
    }

    @Test
    fun `resolveProjectId should find 1st level project`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(
            root1Cat1Id,
            sut.resolveProjectId("Root1:CAT1", databaseMock)
        )
    }

    @Test
    fun `resolveProjectId should find 2nd level project`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        assertEquals(
            root1Cat1Cat11Id,
            sut.resolveProjectId("Root1:Cat1:cat11", databaseMock)
        )
    }

    @Test
    fun `resolveProjectId should add missing root project`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        sut.resolveProjectId("Root", databaseMock)

        verifySuspend { projectDaoMock.add(matching<Project> { it.name == "Root" }) }
    }

    @Test
    fun `resolveProjectId should add missing sub-project`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        sut.resolveProjectId("Root2:My category", databaseMock)

        verifySuspend { projectDaoMock.add(matching<Project> { it.name == "My category" && it.parentId == root2Id }) }
    }
}
