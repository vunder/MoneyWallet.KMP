package ru.alexeystarchikov.moneywallet.viewModels

import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal

class CategoriesViewModelUnitTest {
    private lateinit var daoMock: CategoryDao
    private lateinit var sut: CategoriesViewModel

    @Before
    fun prepare() {
        val dbMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        daoMock = Mockito.mock(CategoryDao::class.java)
        Mockito.`when`(daoMock.all).thenReturn(flowOf(emptyList()))
        Mockito.`when`(daoMock.getAllFlow(Mockito.anyString())).thenReturn(flowOf(emptyList()))
        Mockito.`when`(dbMock.categoryDao).thenReturn(daoMock)
        Mockito.`when`(dbMock.currencyDao).thenReturn(Mockito.mock(CurrencyDao::class.java))
        sut = CategoriesViewModel(MoneyWalletDatabase(dbMock))
    }

    @Test
    fun shouldReturnAllEntitiesOnFirstQuery() {
        runBlocking {
            sut.categories.firstOrNull()
        }
        Mockito.verify(daoMock, Mockito.only()).all
        Mockito.verifyNoMoreInteractions(daoMock)
    }

    @Test
    fun shouldReturnFilteredEntities() {
        runBlocking {
            sut.setQuery("foo")
            sut.categories.firstOrNull()
        }
        Mockito.verify(daoMock, Mockito.never()).all
        Mockito.verify(daoMock, Mockito.only()).getAllFlow("foo")
        Mockito.verifyNoMoreInteractions(daoMock)
    }

    @Test
    fun shouldReturnAllEntitiesAfterSettingEmptyFilter() {
        runBlocking {
            sut.setQuery("foo")
            sut.setQuery("")
            sut.categories.firstOrNull()
        }
        Mockito.verify(daoMock, Mockito.only()).all
        Mockito.verifyNoMoreInteractions(daoMock)
    }
}
