package ru.alexeystarchikov.moneywallet.viewModels

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.benasher44.uuid.Uuid
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.models.Tag

@ExperimentalCoroutinesApi
class TagEditViewModelUnitTest {
    private lateinit var viewModel: TagEditViewModel
    private lateinit var tagDaoMock: TagDao

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        tagDaoMock = mockk<TagDao> {
            every { hasTag(any()) } returns false
        }
        val internalMock = mockk<MoneyWalletDatabaseInternal> {
            every { tagDao } returns tagDaoMock
        }
        val databaseMock = MoneyWalletDatabase(internalMock)
        viewModel = TagEditViewModel(databaseMock)
    }

    @Test
    fun shouldNotHaveTag() {
        Assertions.assertNull(viewModel.tagData.value)
    }

    @Test
    fun shouldRaiseTagAfterEdit() {
        viewModel.edit()
        Assertions.assertNotNull(viewModel.tagData.value)
    }

    @Test
    fun shouldNotBeAbleToSaveByDefault() {
        viewModel.edit()
        Assertions.assertFalse(viewModel.canSave.value)
    }

    @Test
    fun shouldBeAbleToSaveWithCorrectName() {
        viewModel.edit()
        viewModel.setTagName("Foo")
        Assertions.assertTrue(viewModel.canSave.value)
    }

    @Test
    fun shouldNotBeAbleToSaveWithIncorrectName() {
        viewModel.edit()
        viewModel.setTagName("")
        Assertions.assertFalse(viewModel.canSave.value)
    }

    @Test
    fun shouldNotBeAbleToSaveWithIncorrectSequence() {
        viewModel.edit()
        viewModel.setTagName("Foo")
        viewModel.setTagName("")
        Assertions.assertFalse(viewModel.canSave.value)
    }

    @Test
    fun shouldBeAbleToSaveWithCorrectSequence() {
        viewModel.edit()
        viewModel.setTagName("Foo")
        viewModel.setTagName("")
        viewModel.setTagName("Boo")
        Assertions.assertTrue(viewModel.canSave.value)
    }

    @Test
    fun shouldNotBeAbleToSaveWhenTagExists() {
        val id = Uuid.randomUUID()
        every { tagDaoMock[id] } returns Tag(id, "Foo")
        every { tagDaoMock.hasTag("Boo") } returns true

        viewModel.edit(id)
        viewModel.setTagName("Boo")
        Assertions.assertFalse(viewModel.canSave.value)
    }

    @Test
    fun shouldBeAbleToSaveWhenTagNotExists() {
        val id = Uuid.randomUUID()
        every { tagDaoMock[id] } returns Tag(id, "Foo")
        every { tagDaoMock.hasTag("Boo") } returns false

        viewModel.edit(id)
        viewModel.setTagName("Boo")
        Assertions.assertTrue(viewModel.canSave.value)
    }
}
