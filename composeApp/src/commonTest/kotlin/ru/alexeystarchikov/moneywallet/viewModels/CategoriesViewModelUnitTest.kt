package ru.alexeystarchikov.moneywallet.viewModels

import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.logical.not
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Category
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class CategoriesViewModelUnitTest {
    private val structuredFlow = MutableSharedFlow<List<CategoryWithLevel>>(1)
    private lateinit var categoryDaoMock: CategoryDao
    private lateinit var databaseMock: IMoneyWalletDatabase
    private lateinit var modelFactoryMock: CategoryUiModelFactory
    private lateinit var sut: CategoriesViewModel

    @BeforeTest
    fun setup() {
        categoryDaoMock = mock(MockMode.autofill) {
            every { getStructured() } returns structuredFlow
        }
        databaseMock = mock(MockMode.autofill) {
            every { categoryDao } returns categoryDaoMock
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body.invoke() }
        }

        modelFactoryMock = mock()

        sut = CategoriesViewModel(databaseMock, modelFactoryMock, mock<CrashLogger>(MockMode.autofill))
    }

    @Test
    fun `add should add category with name`() = runTest {
        sut.add("name", "", false, null).join()

        verifySuspend { categoryDaoMock.add(matches { it.name == "name" }) }
    }

    @Test
    fun `add should add category with description`() = runTest {
        sut.add("", "foo boo", false, null).join()

        verifySuspend { categoryDaoMock.add(matches { it.description == "foo boo" }) }
    }

    @Test
    fun `add should add category with null description when description is blank`() = runTest {
        sut.add("", "  ", false, null).join()

        verifySuspend { categoryDaoMock.add(matches { it.description == null }) }
    }

    @Test
    fun `add should add category with isIncome`() = runTest {
        listOf(true, false).forEach { isIncome ->
            sut.add("name", "", isIncome, null).join()

            verifySuspend { categoryDaoMock.add(matches { it.isIncome == isIncome }) }
        }
    }

    @Test
    fun `add should add category with fullName as name when parent is null`() = runTest {
        sut.add("goo", "", false, null).join()

        verifySuspend { categoryDaoMock.add(matches { it.fullName == "goo" }) }
    }

    @Test
    fun `add should add category with fullName as name and parent's fullName`() = runTest {
        val parent =
            CategoryUiModel.IncomeCategoryUiModel(
                id = Uuid.new(),
                name = "",
                sourceName = "",
                fullName = "parent"
            )

        sut.add("name", "", false, parent).join()

        verifySuspend { categoryDaoMock.add(matches { it.fullName == "parent:name" }) }
    }

    @Test
    fun `add should add category with parent`() = runTest {
        val parentId = Uuid.random()
        val parent = CategoryUiModel.IncomeCategoryUiModel(
            id = parentId,
            name = "",
            sourceName = "",
            fullName = ""
        )

        sut.add("", "", false, parent).join()

        verifySuspend { categoryDaoMock.add(matches { it.parentId == parentId }) }
    }

    @Test
    fun `update should run code in transaction`() = runTest {
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(null)

        sut.update(Category()).join()

        verifySuspend { databaseMock.runInTransaction(any()) }
    }

    @Test
    fun `update should call update once when fullName did not change`() = runTest {
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(fullName = "1:2:3"))

        sut.update(Category(fullName = "1:2:3")).join()

        verifySuspend(VerifyMode.exactly(1)) { categoryDaoMock.update(any()) }
    }

    @Test
    fun `update should call update multiple times when fullName did not change`() = runTest {
        val id = Uuid.random()
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(fullName = "1"))
        everySuspend { categoryDaoMock.getSubcategories(id) } returns listOf(
            Category(fullName = "1"),
            Category(fullName = "1"),
            Category(fullName = "1")
        )
        everySuspend { categoryDaoMock.getSubcategories(not(id)) } returns emptyList()

        sut.update(Category(id = id, fullName = "1:2:3")).join()

        verifySuspend(VerifyMode.exactly(4)) { categoryDaoMock.update(any()) }
    }

    @Test
    fun `categories should form categories with paddings according to level`() = runTest {
        every {
            modelFactoryMock.from(any<Category>(), any())
        } calls { (c: Category, n: String?) ->
            CategoryUiModel.IncomeCategoryUiModel(
                id = c.id,
                name = c.name,
                sourceName = n ?: c.name,
                fullName = c.fullName ?: c.name
            )
        }
        structuredFlow.emit(
            listOf(
                CategoryWithLevel(name = "C1", level = 0),
                CategoryWithLevel(name = "C2", level = 1),
                CategoryWithLevel(name = "C3", level = 2)
            )
        )

        val result = sut.categories.first()

        assertEquals("C1", result[0].name)
        assertEquals("     C2", result[1].name)
        assertEquals("          C3", result[2].name)
    }

    @Test
    fun `delete should delete category`() = runTest {
        val dbCategory = Category(id = Uuid.random(), fullName = "parent")
        every { categoryDaoMock.getFlow(dbCategory.id) } returns flowOf(dbCategory)
        everySuspend { categoryDaoMock.getSubcategories(dbCategory.id) } returns emptyList()

        sut.delete(dbCategory.id).join()

        verifySuspend { categoryDaoMock.delete(dbCategory) }
    }

    @Test
    fun `delete should not call dao delete when category not found`() = runTest {
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(null)

        sut.delete(Uuid.random()).join()

        verifySuspend(VerifyMode.not) { categoryDaoMock.delete(any()) }
    }

    @Test
    fun `delete should reset fullName of subcategories when deleting root category`() = runTest {
        val parent = Category(id = Uuid.random(), name = "root", fullName = "root")
        val sub = Category(id = Uuid.random(), name = "sub", fullName = "root:sub", parentId = parent.id)
        every { categoryDaoMock.getFlow(parent.id) } returns flowOf(parent)
        everySuspend { categoryDaoMock.getSubcategories(parent.id) } returns listOf(sub)
        everySuspend { categoryDaoMock.getSubcategories(sub.id) } returns emptyList()

        sut.delete(parent.id).join()

        verifySuspend { categoryDaoMock.update(matches { it.id == sub.id && it.fullName == "sub" && it.parentId == null }) }
    }

    @Test
    fun `categories should keep matching categories with their ancestors`() = runTest {
        val root = CategoryWithLevel(id = Uuid.random(), name = "root", level = 0, fullName = "root")
        val child = CategoryWithLevel(id = Uuid.random(), name = "child", level = 1, fullName = "root:child", parentId = root.id)
        val other = CategoryWithLevel(id = Uuid.random(), name = "other", level = 0, fullName = "other")
        every {
            modelFactoryMock.from(any<Category>(), any())
        } calls { (c: Category, n: String?) ->
            CategoryUiModel.IncomeCategoryUiModel(id = c.id, name = c.name, sourceName = n ?: c.name, fullName = c.fullName ?: c.name)
        }
        everySuspend { categoryDaoMock.getAll(any()) } returns flowOf(listOf(Category(id = child.id)))
        structuredFlow.emit(listOf(root, child, other))

        sut.setQuery("child")
        val result = sut.categories.first()

        assertEquals(listOf(root.id, child.id), result.map { it.id })
    }
}
