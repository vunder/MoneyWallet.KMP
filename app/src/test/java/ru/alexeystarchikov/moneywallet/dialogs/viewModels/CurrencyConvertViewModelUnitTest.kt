package ru.alexeystarchikov.moneywallet.dialogs.viewModels

import io.mockk.mockk
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import java.math.BigDecimal

class CurrencyConvertViewModelUnitTest {
    private var mViewModel: CurrencyConvertViewModel? = null

    @BeforeEach
    fun setup() {
        val internalMock = mockk<MoneyWalletDatabaseInternal>()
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
