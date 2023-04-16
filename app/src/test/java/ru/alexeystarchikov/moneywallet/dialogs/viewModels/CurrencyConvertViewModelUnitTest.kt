package ru.alexeystarchikov.moneywallet.dialogs.viewModels

import org.junit.jupiter.api.*
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import java.math.BigDecimal

class CurrencyConvertViewModelUnitTest {
    private var mViewModel: CurrencyConvertViewModel? = null

    @BeforeEach
    fun setup() {
        val internalMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        Mockito.`when`(internalMock.currencyDao).thenReturn(Mockito.mock(CurrencyDao::class.java))
        Mockito.`when`(internalMock.accountDao).thenReturn(Mockito.mock(AccountDao::class.java))
        Mockito.`when`(internalMock.categoryDao).thenReturn(Mockito.mock(CategoryDao::class.java))
        Mockito.`when`(internalMock.projectDao).thenReturn(Mockito.mock(ProjectDao::class.java))
        mViewModel = CurrencyConvertViewModel(MoneyWalletDatabase(internalMock))
    }

    @Test
    fun round() {
        val result = mViewModel!!.round(BigDecimal.valueOf(10.122422), 3)
        Assertions.assertEquals("10.122", result.toString())
    }

    @Test
    fun round_stripZeros() {
        val result = mViewModel!!.round(BigDecimal.valueOf(10.1), 3)
        Assertions.assertEquals("10.1", result.toString())
    }
}
