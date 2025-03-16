package ru.alexeystarchikov.moneywallet.viewModels

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import kotlin.test.*
import kotlin.uuid.Uuid

class CategoriesViewModelUnitTest {
    private lateinit var categoryDaoMock: CategoryDao
    private lateinit var modelFactoryMock: CategoryUiModelFactory
    private lateinit var sut: CategoriesViewModel

    @BeforeTest
    fun setup() {
        categoryDaoMock = mockk(relaxed = true)
        val dbMock = mockk<MoneyWalletDatabaseInternal>(relaxed = true) {
            every { categoryDao } returns categoryDaoMock
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        modelFactoryMock = mockk()

        sut = CategoriesViewModel(databaseMock, modelFactoryMock)
    }

    @Test
    fun `add should add category with name`() {
        sut.add("name", "", false, null)

        verify { categoryDaoMock.add(match { it.name == "name" }) }
    }

    @Test
    fun `add should add category with description`() {
        sut.add("", "foo boo", false, null)

        verify { categoryDaoMock.add(match { it.description == "foo boo" }) }
    }

    @Test
    fun `add should add category with null description when description is blank`() {
        sut.add("", "  ", false, null)

        verify { categoryDaoMock.add(match { it.description == null }) }
    }

    @Test
    fun `add should add category with isIncome`() {
        listOf(true, false).forEach { isIncome ->
            sut.add("name", "", isIncome, null)

            verify { categoryDaoMock.add(match { it.isIncome == isIncome }) }
        }
    }

    @Test
    fun `add should add category with fullName as name when parent is null`() {
        sut.add("goo", "", false, null)

        verify { categoryDaoMock.add(match { it.fullName == "goo" }) }
    }

    @Test
    fun `add should add category with fullName as name and parent's fullName`() {
        val parent = mockk<CategoryUiModel>(relaxed = true) { every { fullName } returns "parent" }

        sut.add("name", "", false, parent)

        verify { categoryDaoMock.add(match { it.fullName == "parent:name" }) }
    }

    @Test
    fun `add should add category with parent`() {
        val parentId = Uuid.random()
        val parent = mockk<CategoryUiModel>(relaxed = true) { every { id } returns parentId }

        sut.add("", "", false, parent)

        verify { categoryDaoMock.add(match { it.parentId == parentId }) }
    }
}