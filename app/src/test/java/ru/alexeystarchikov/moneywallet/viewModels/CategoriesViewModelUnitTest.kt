package ru.alexeystarchikov.moneywallet.viewModels

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.eventbus.EventBus

class CategoriesViewModelUnitTest {
    private lateinit var daoMock: CategoryDao
    private lateinit var sut: CategoriesViewModel

    @Before
    fun prepare() {
        val dbMock = Mockito.mock(MoneyWalletDatabase::class.java)
        daoMock = Mockito.mock(CategoryDao::class.java)
        Mockito.`when`(daoMock.allFlow)
        Mockito.`when`(daoMock.getAllFlow(Mockito.anyString()))
        Mockito.`when`(dbMock.categoryDao).thenReturn(daoMock)
        sut = CategoriesViewModel(dbMock, Mockito.mock(EventBus::class.java))
    }

    @Test
    fun shouldReturnAllEntitiesOnFirstQuery() {
        runBlocking {
            sut.categories.first()
        }
        Mockito.verify(daoMock.allFlow, Mockito.only())
        Mockito.verifyNoMoreInteractions(daoMock)
    }

    @Test
    fun shouldReturnFilteredEntities() {
        runBlocking {
            sut.setQuery("foo")
            sut.categories.first()
        }
        Mockito.verify(daoMock.allFlow, Mockito.never())
        Mockito.verify(daoMock.getAllFlow("foo"), Mockito.only())
        Mockito.verifyNoMoreInteractions(daoMock)
    }

    @Test
    fun shouldReturnAllEntitiesAfterSettingEmptyFilter() {
        runBlocking {
            sut.setQuery("foo")
            sut.setQuery("")
            sut.categories.first()
        }
        Mockito.verify(daoMock.allFlow, Mockito.only())
        Mockito.verifyNoMoreInteractions(daoMock)
    }
}
