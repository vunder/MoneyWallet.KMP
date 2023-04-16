package ru.alexeystarchikov.moneywallet.viewModels

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.models.Tag
import java.util.*

@ExperimentalCoroutinesApi
class TagEditViewModelUnitTest {
    private lateinit var viewModel: TagEditViewModel
    private lateinit var tagDao: TagDao

    @get:Rule
    var rule = InstantTaskExecutorRule()

    @Before
    fun setup() {
        tagDao = Mockito.mock(TagDao::class.java)
        val internalMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        Mockito.`when`(internalMock.tagDao).thenReturn(tagDao)
        Mockito.`when`(internalMock.currencyDao).thenReturn(Mockito.mock(CurrencyDao::class.java))
        Mockito.`when`(internalMock.accountDao).thenReturn(Mockito.mock(AccountDao::class.java))
        Mockito.`when`(internalMock.categoryDao).thenReturn(Mockito.mock(CategoryDao::class.java))
        Mockito.`when`(internalMock.projectDao).thenReturn(Mockito.mock(ProjectDao::class.java))
        val databaseMock = MoneyWalletDatabase(internalMock)
        viewModel = TagEditViewModel(databaseMock)
    }

    @Test
    fun shouldNotHaveTag() {
        Assert.assertNull(viewModel.tagData.value)
    }

    @Test
    fun shouldRaiseTagAfterEdit() {
        viewModel.edit()
        Assert.assertNotNull(viewModel.tagData.value)
    }

    @Test
    fun shouldNotBeAbleToSaveByDefault() {
        viewModel.edit()
        Assert.assertFalse(viewModel.canSave.value!!)
    }

    @Test
    fun shouldBeAbleToSaveWithCorrectName() {
        viewModel.edit()
        viewModel.setTagName("Foo")
        Assert.assertTrue(viewModel.canSave.value!!)
    }

    @Test
    fun shouldNotBeAbleToSaveWithIncorrectName() {
        viewModel.edit()
        viewModel.setTagName("")
        Assert.assertFalse(viewModel.canSave.value!!)
    }

    @Test
    fun shouldNotBeAbleToSaveWithIncorrectSequence() {
        viewModel.edit()
        viewModel.setTagName("Foo")
        viewModel.setTagName("")
        Assert.assertFalse(viewModel.canSave.value!!)
    }

    @Test
    fun shouldBeAbleToSaveWithCorrectSequence() {
        viewModel.edit()
        viewModel.setTagName("Foo")
        viewModel.setTagName("")
        viewModel.setTagName("Boo")
        Assert.assertTrue(viewModel.canSave.value!!)
    }

    @Test
    fun shouldNotBeAbleToSaveWhenTagExists() {
        val id = UUID.randomUUID()
        Mockito.`when`(tagDao[id]).thenReturn(Tag(id, "Foo"))
        Mockito.`when`(tagDao.hasTag("Boo")).thenReturn(true)
        viewModel.edit(id)
        viewModel.setTagName("Boo")
        Assert.assertFalse(viewModel.canSave.value!!)
    }

    @Test
    fun shouldBeAbleToSaveWhenTagNotExists() {
        val id = UUID.randomUUID()
        Mockito.`when`(tagDao[id]).thenReturn(Tag(id, "Foo"))
        Mockito.`when`(tagDao.hasTag("Boo")).thenReturn(false)
        viewModel.edit(id)
        viewModel.setTagName("Boo")
        Assert.assertTrue(viewModel.canSave.value!!)
    }
}
