package ru.alexeystarchikov.moneywallet.dialogs.viewModels;

import org.junit.Assert;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabaseInternal;

import static org.mockito.Mockito.mock;

public class CurrencyConvertViewModelUnitTest {
    private CurrencyConvertViewModel mViewModel;

    @Before
    public void setup() {
        MoneyWalletDatabaseInternal internalMock = mock(MoneyWalletDatabaseInternal.class);
        mViewModel = new CurrencyConvertViewModel(new MoneyWalletDatabase(internalMock));
    }

    @Test
    public void round() {
        BigDecimal result = mViewModel.round(BigDecimal.valueOf(10.122422), 3);
        Assert.assertEquals("10.122", result.toString());
    }

    @Test
    public void round_stripZeros() {
        BigDecimal result = mViewModel.round(BigDecimal.valueOf(10.1), 3);
        Assert.assertEquals("10.1", result.toString());
    }
}
