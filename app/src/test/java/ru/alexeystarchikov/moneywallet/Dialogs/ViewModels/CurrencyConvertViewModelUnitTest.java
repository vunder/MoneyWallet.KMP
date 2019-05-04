package ru.alexeystarchikov.moneywallet.Dialogs.ViewModels;

import org.junit.Assert;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;

public class CurrencyConvertViewModelUnitTest {
    private CurrencyConvertViewModel mViewModel;

    @Before
    public void setup() {
        mViewModel = new CurrencyConvertViewModel(null);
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
