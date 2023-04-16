package ru.alexeystarchikov.moneywallet.viewModels

import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import ru.alexeystarchikov.moneywallet.dao.TagDao

class TagsViewModelUnitTest {
    private lateinit var daoMock: TagDao
    private lateinit var sut: TagsViewModel

    @Before
    fun prepare() {
        val dbMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        daoMock = Mockito.mock(TagDao::class.java)
        Mockito.`when`(daoMock.observeAll()).thenReturn(flowOf(emptyList()))
        Mockito.`when`(daoMock.queryAll(Mockito.anyString())).thenReturn(flowOf(emptyList()))
        Mockito.`when`(dbMock.tagDao).thenReturn(daoMock)
        Mockito.`when`(dbMock.currencyDao).thenReturn(Mockito.mock(CurrencyDao::class.java))
        Mockito.`when`(dbMock.accountDao).thenReturn(Mockito.mock(AccountDao::class.java))
        Mockito.`when`(dbMock.categoryDao).thenReturn(Mockito.mock(CategoryDao::class.java))
        Mockito.`when`(dbMock.projectDao).thenReturn(Mockito.mock(ProjectDao::class.java))
        sut = TagsViewModel(MoneyWalletDatabase(dbMock))
    }

    @Test
    fun shouldReturnAllEntitiesOnFirstQuery() {
        runBlocking {
            sut.tags.firstOrNull()
        }
        Mockito.verify(daoMock, Mockito.only()).observeAll()
        Mockito.verifyNoMoreInteractions(daoMock)
    }

    @Test
    fun shouldReturnFilteredEntities() {
        runBlocking {
            sut.setQuery("foo")
            sut.tags.firstOrNull()
        }
        Mockito.verify(daoMock, Mockito.never()).observeAll()
        Mockito.verify(daoMock, Mockito.only()).queryAll("foo")
        Mockito.verifyNoMoreInteractions(daoMock)
    }

    @Test
    fun shouldReturnAllEntitiesAfterSettingEmptyFilter() {
        runBlocking {
            sut.setQuery("foo")
            sut.setQuery("")
            sut.tags.firstOrNull()
        }
        Mockito.verify(daoMock, Mockito.only()).observeAll()
        Mockito.verifyNoMoreInteractions(daoMock)
    }
}
