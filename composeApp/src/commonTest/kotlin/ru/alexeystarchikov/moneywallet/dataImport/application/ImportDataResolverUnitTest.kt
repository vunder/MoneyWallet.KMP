package ru.alexeystarchikov.moneywallet.dataImport.application

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import java.math.BigDecimal
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class ImportDataResolverUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var categoryDaoMock: CategoryDao
    private lateinit var databaseMock: MoneyWalletDatabase

    private val root1Id = Uuid.random()
    private val root2Id = Uuid.random()
    private val root1Cat1Id = Uuid.random()
    private val root1Cat1Cat11Id = Uuid.random()

    @BeforeTest
    fun setup() {
        accountDaoMock = mockk<AccountDao> {
            every { all } returns flowOf(emptyList())
        }
        categoryDaoMock = mockk<CategoryDao> {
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
            every { add(any<Category>()) } returns Unit
        }

        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { accountDao } returns accountDaoMock
            every { categoryDao } returns categoryDaoMock
        }

        databaseMock = MoneyWalletDatabase(dbMock)
    }

    @Test
    fun `create should get database data`() = runTest {
        ImportDataResolver.create(databaseMock)

        verify {
            accountDaoMock.all
            categoryDaoMock.all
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

        verify { categoryDaoMock.add(match<Category> { it.name == "Root" && it.isIncome }) }
    }

    @Test
    fun `resolveCategoryId should add missing root expense category with zero`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        sut.resolveCategoryId("Root", BigDecimal.ZERO, databaseMock)

        verify { categoryDaoMock.add(match<Category> { it.name == "Root" && !it.isIncome }) }
    }

    @Test
    fun `resolveCategoryId should add missing root expense category`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        sut.resolveCategoryId("Root", BigDecimal.TEN.negate(), databaseMock)

        verify { categoryDaoMock.add(match<Category> { it.name == "Root" && !it.isIncome }) }
    }

    @Test
    fun `resolveCategoryId should add missing sub-category`() = runTest {
        val sut = ImportDataResolver.create(databaseMock)

        sut.resolveCategoryId("Root2:My category", BigDecimal.ONE, databaseMock)

        verify { categoryDaoMock.add(match<Category> { it.name == "My category" && it.isIncome && it.parentId == root2Id }) }
    }
}