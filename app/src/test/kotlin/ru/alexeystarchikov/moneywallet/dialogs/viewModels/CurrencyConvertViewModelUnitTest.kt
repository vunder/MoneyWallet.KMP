package ru.alexeystarchikov.moneywallet.dialogs.viewModels

import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabaseInternal
import java.math.BigDecimal

class CurrencyConvertViewModelUnitTest {
    private var mViewModel: CurrencyConvertViewModel? = null
    @Before
    fun setup() {
        val internalMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        mViewModel = CurrencyConvertViewModel(MoneyWalletDatabase(internalMock))
    }

    @Test
    fun round() {
        val result = mViewModel!!.round(BigDecimal.valueOf(10.122422), 3)
        Assert.assertEquals("10.122", result.toString())
    }

    @Test
    fun round_stripZeros() {
        val result = mViewModel!!.round(BigDecimal.valueOf(10.1), 3)
        Assert.assertEquals("10.1", result.toString())
    }
}
