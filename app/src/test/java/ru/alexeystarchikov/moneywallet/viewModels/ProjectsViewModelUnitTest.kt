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

class ProjectsViewModelUnitTest {
    private lateinit var daoMock: ProjectDao
    private lateinit var sut: ProjectsViewModel

    @Before
    fun prepare() {
        val dbMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        daoMock = Mockito.mock(ProjectDao::class.java)
        Mockito.`when`(daoMock.all).thenReturn(flowOf(emptyList()))
        Mockito.`when`(daoMock.getAllFlow(Mockito.anyString())).thenReturn(flowOf(emptyList()))
        Mockito.`when`(dbMock.projectDao).thenReturn(daoMock)
        Mockito.`when`(dbMock.currencyDao).thenReturn(Mockito.mock(CurrencyDao::class.java))
        Mockito.`when`(dbMock.accountDao).thenReturn(Mockito.mock(AccountDao::class.java))
        Mockito.`when`(dbMock.categoryDao).thenReturn(Mockito.mock(CategoryDao::class.java))
        Mockito.`when`(dbMock.projectDao).thenReturn(Mockito.mock(ProjectDao::class.java))
        sut = ProjectsViewModel(MoneyWalletDatabase(dbMock))
    }

    @Test
    fun shouldReturnAllEntitiesOnFirstQuery() {
        runBlocking {
            sut.projects.firstOrNull()
        }
        Mockito.verify(daoMock, Mockito.only()).all
        Mockito.verifyNoMoreInteractions(daoMock)
    }

    @Test
    fun shouldReturnFilteredEntities() {
        runBlocking {
            sut.setQuery("foo")
            sut.projects.firstOrNull()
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
            sut.projects.firstOrNull()
        }
        Mockito.verify(daoMock, Mockito.only()).all
        Mockito.verifyNoMoreInteractions(daoMock)
    }
}
