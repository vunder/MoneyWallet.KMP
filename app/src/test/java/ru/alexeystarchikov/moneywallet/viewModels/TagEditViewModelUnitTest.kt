package ru.alexeystarchikov.moneywallet.viewModels

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import org.junit.Assert
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.mockito.Mockito
import org.mockito.Mockito.mock
import org.powermock.core.classloader.annotations.PrepareForTest
import org.powermock.modules.junit4.PowerMockRunner
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.models.Tag
import java.util.*

@RunWith(PowerMockRunner::class)
@PrepareForTest(MoneyWalletDatabase::class)
class TagEditViewModelUnitTest {
    private lateinit var viewModel: TagEditViewModel
    private lateinit var tagDao: TagDao

    @Rule
    var rule: TestRule = InstantTaskExecutorRule()

    @Before
    fun setup() {
        tagDao = mock(TagDao::class.java)
        val internalMock = mock(MoneyWalletDatabaseInternal::class.java)
        Mockito.`when`(internalMock.tagDao).thenReturn(tagDao)
        val databaseMock = MoneyWalletDatabase(internalMock)
        val eventBusMock = mock(EventBus::class.java)
        viewModel = TagEditViewModel(databaseMock, eventBusMock)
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
