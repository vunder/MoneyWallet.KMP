package ru.alexeystarchikov.moneywallet.viewModels

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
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

@ExperimentalCoroutinesApi
class CategoriesViewModelUnitTest {
    private lateinit var daoMock: CategoryDao
    private lateinit var sut: CategoriesViewModel

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher(TestCoroutineScheduler())

    @Before
    fun prepare() {
        Dispatchers.setMain(testDispatcher)

        val dbMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        daoMock = Mockito.mock(CategoryDao::class.java)
        Mockito.`when`(daoMock.all).thenReturn(flowOf(emptyList()))
        Mockito.`when`(daoMock.getAllFlow(Mockito.anyString())).thenReturn(flowOf(emptyList()))
        Mockito.`when`(dbMock.categoryDao).thenReturn(daoMock)
        Mockito.`when`(dbMock.currencyDao).thenReturn(Mockito.mock(CurrencyDao::class.java))
        Mockito.`when`(dbMock.accountDao).thenReturn(Mockito.mock(AccountDao::class.java))
        Mockito.`when`(dbMock.categoryDao).thenReturn(Mockito.mock(CategoryDao::class.java))
        Mockito.`when`(dbMock.projectDao).thenReturn(Mockito.mock(ProjectDao::class.java))
        sut = CategoriesViewModel(MoneyWalletDatabase(dbMock))
    }

    @Test
    fun shouldReturnAllEntitiesOnFirstQuery() = runTest {
        sut.categories.firstOrNull()
        Mockito.verify(daoMock, Mockito.only()).all
        Mockito.verifyNoMoreInteractions(daoMock)
    }

    @Test
    fun shouldReturnFilteredEntities() = runTest {
        sut.setQuery("foo")
        sut.categories.firstOrNull()
        Mockito.verify(daoMock, Mockito.never()).all
        Mockito.verify(daoMock, Mockito.only()).getAllFlow("foo")
        Mockito.verifyNoMoreInteractions(daoMock)
    }

    @Test
    fun shouldReturnAllEntitiesAfterSettingEmptyFilter() = runTest {
        sut.setQuery("foo")
        sut.setQuery("")
        sut.categories.firstOrNull()

        Mockito.verify(daoMock, Mockito.only()).all
        Mockito.verifyNoMoreInteractions(daoMock)
    }
}
