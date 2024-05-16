package ru.alexeystarchikov.moneywallet.viewModels

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Rule
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.models.Tag
import java.util.UUID

@ExperimentalCoroutinesApi
class TagEditViewModelUnitTest {
    private lateinit var viewModel: TagEditViewModel
    private lateinit var tagDao: TagDao

    @get:Rule
    var rule = InstantTaskExecutorRule()

    @BeforeEach
    fun setup() {
        tagDao = Mockito.mock(TagDao::class.java)
        val internalMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        Mockito.`when`(internalMock.tagDao).thenReturn(tagDao)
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
        val id = UUID.randomUUID()
        Mockito.`when`(tagDao[id]).thenReturn(Tag(id, "Foo"))
        Mockito.`when`(tagDao.hasTag("Boo")).thenReturn(true)
        viewModel.edit(id)
        viewModel.setTagName("Boo")
        Assertions.assertFalse(viewModel.canSave.value)
    }

    @Test
    fun shouldBeAbleToSaveWhenTagNotExists() {
        val id = UUID.randomUUID()
        Mockito.`when`(tagDao[id]).thenReturn(Tag(id, "Foo"))
        Mockito.`when`(tagDao.hasTag("Boo")).thenReturn(false)
        viewModel.edit(id)
        viewModel.setTagName("Boo")
        Assertions.assertTrue(viewModel.canSave.value)
    }
}
