package ru.alexeystarchikov.moneywallet.viewModels

import kotlinx.coroutines.flow.flowOf
import org.junit.Before
import org.mockito.Mockito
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
        Mockito.`when`(daoMock.getAll(Mockito.anyString())).thenReturn(flowOf(emptyList()))
        Mockito.`when`(dbMock.projectDao).thenReturn(daoMock)
        sut = ProjectsViewModel(MoneyWalletDatabase(dbMock))
    }
}
