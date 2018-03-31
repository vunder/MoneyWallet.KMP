package ru.alexeystarchikov.moneywallet.ViewModels;

import junit.framework.Assert;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;

import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.NegativeSignUsage;

public class AmountViewModelUnitTest {

    private AmountViewModel mViewModel;
    private Currency mCurrency;

    @Before
    public void setup() {
        mViewModel = new AmountViewModel();
        mCurrency = new Currency();
        mCurrency.setDigits(2);
        mViewModel.setup(BigDecimal.ZERO, mCurrency, false, NegativeSignUsage.DontCare);
    }

    @Test
    public void shouldReturn524() {
        mViewModel.inputNumber("5");
        mViewModel.inputNumber("2");
        mViewModel.inputNumber("4");
        Assert.assertEquals(524d, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void shouldReturn524Too() {
        mViewModel.inputNumber("5");
        mViewModel.inputNumber("2");
        mViewModel.inputNumber("4");
        mViewModel.separator();
        Assert.assertEquals(524d, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void shouldReturn524_1() {
        mViewModel.inputNumber("5");
        mViewModel.inputNumber("2");
        mViewModel.inputNumber("4");
        mViewModel.separator();
        mViewModel.inputNumber("1");
        Assert.assertEquals(524.1, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void shouldReturn123_456() {
        mViewModel.inputNumber("1");
        mViewModel.inputNumber("2");
        mViewModel.inputNumber("3");
        mViewModel.separator();
        mViewModel.inputNumber("4");
        mViewModel.inputNumber("5");
        mViewModel.inputNumber("6");
        Assert.assertEquals(123.456, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void shouldReturn583839_5831() {
        mViewModel.inputNumber("5");
        mViewModel.inputNumber("8");
        mViewModel.inputNumber("3");
        mViewModel.inputNumber("8");
        mViewModel.inputNumber("3");
        mViewModel.inputNumber("9");
        mViewModel.separator();
        mViewModel.inputNumber("5");
        mViewModel.inputNumber("8");
        mViewModel.inputNumber("3");
        mViewModel.inputNumber("1");
        Assert.assertEquals(583839.5831, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void shouldReturn123_456_del_del_del() {
        mViewModel.inputNumber("1");
        mViewModel.inputNumber("2");
        mViewModel.inputNumber("3");
        mViewModel.separator();
        mViewModel.inputNumber("4");
        mViewModel.inputNumber("5");
        mViewModel.inputNumber("6");
        mViewModel.back();
        mViewModel.back();
        mViewModel.back();
        Assert.assertEquals(123d, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void shouldReturn123_456_del_del_del_1() {
        mViewModel.inputNumber("1");
        mViewModel.inputNumber("2");
        mViewModel.inputNumber("3");
        mViewModel.separator();
        mViewModel.inputNumber("4");
        mViewModel.inputNumber("5");
        mViewModel.inputNumber("6");
        mViewModel.back();
        mViewModel.back();
        mViewModel.back();
        mViewModel.inputNumber("1");
        Assert.assertEquals(123.1, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void shouldReturn123_456_del_del_del_del() {
        mViewModel.inputNumber("1");
        mViewModel.inputNumber("2");
        mViewModel.inputNumber("3");
        mViewModel.separator();
        mViewModel.inputNumber("4");
        mViewModel.inputNumber("5");
        mViewModel.inputNumber("6");
        mViewModel.back();
        mViewModel.back();
        mViewModel.back();
        mViewModel.back();
        Assert.assertEquals(12d, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void shouldReturn123_456_del_del_del_del_1() {
        mViewModel.inputNumber("1");
        mViewModel.inputNumber("2");
        mViewModel.inputNumber("3");
        mViewModel.separator();
        mViewModel.inputNumber("4");
        mViewModel.inputNumber("5");
        mViewModel.inputNumber("6");
        mViewModel.back();
        mViewModel.back();
        mViewModel.back();
        mViewModel.back();
        mViewModel.inputNumber("1");
        Assert.assertEquals(121d, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void replacingOperations() {
        mViewModel.inputNumber("1");
        mViewModel.inputNumber("2");
        mViewModel.inputNumber("3");
        mViewModel.plus();
        mViewModel.minus();
        //Assert.assertEquals("123 - ", mViewModel.history());
        mViewModel.multiply();
        //Assert.assertEquals("123 × ", mViewModel.history());
        mViewModel.devide();
        //Assert.assertEquals("123 ÷ ", mViewModel.history());
        Assert.assertEquals("123 + 123 - 246 × 0 ÷ ", mViewModel.getHistory());
    }

    @Test
    public void number_after_operation() {
        mViewModel.inputNumber("1");
        mViewModel.inputNumber("0");
        mViewModel.inputNumber("1");
        mViewModel.plus();
        mViewModel.inputNumber("4");
        mViewModel.inputNumber("2");
        mViewModel.separator();
        mViewModel.inputNumber("1");
        Assert.assertEquals("101 + ", mViewModel.getHistory());
        Assert.assertEquals(42.1, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void plus_operation() {
        mViewModel.setup(BigDecimal.ZERO, mCurrency, false, NegativeSignUsage.DontCare);
        mViewModel.inputNumber("1");
        mViewModel.inputNumber("0");
        mViewModel.inputNumber("1");
        mViewModel.plus();
        mViewModel.inputNumber("4");
        mViewModel.inputNumber("2");
        mViewModel.separator();
        mViewModel.inputNumber("1");
        mViewModel.equals();
        Assert.assertEquals(143.1, mViewModel.getCurrentNumber().doubleValue());
        Assert.assertEquals("", mViewModel.getHistory());
    }

    @Test
    public void plus_minus_operations() {
        mViewModel.setup(BigDecimal.ZERO, mCurrency, false, NegativeSignUsage.DontCare);
        mViewModel.inputNumber("1");
        mViewModel.plus();
        mViewModel.inputNumber("2");
        mViewModel.plus();
        mViewModel.inputNumber("3");
        mViewModel.minus();
        mViewModel.inputNumber("1");
        mViewModel.inputNumber("0");
        mViewModel.plus();
        mViewModel.inputNumber("1");
        mViewModel.inputNumber("5");
        mViewModel.separator();
        mViewModel.inputNumber("1");
        mViewModel.equals();
        Assert.assertEquals(11.1, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void inputingNegative() {
        mViewModel.setup(BigDecimal.TEN, mCurrency, true, NegativeSignUsage.DontCare);
        mViewModel.inputNumber("3");
        mViewModel.multiply();
        mViewModel.inputNumber("2");
        Assert.assertEquals("-3 × ", mViewModel.getHistory());
        mViewModel.equals();
        Assert.assertEquals(-6d, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void startsFromTen() {
        mViewModel.setup(BigDecimal.TEN, mCurrency, false, NegativeSignUsage.DontCare);
        mViewModel.minus();
        mViewModel.inputNumber("3");
        mViewModel.multiply();
        mViewModel.inputNumber("2");
        Assert.assertEquals("10 - 3 × ", mViewModel.getHistory());
        mViewModel.equals();
        Assert.assertEquals(14d, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void changingSign() {
        mViewModel.setup(BigDecimal.TEN, mCurrency, false, NegativeSignUsage.DontCare);
        mViewModel.plus();
        mViewModel.inputNumber("1");
        mViewModel.inputNumber("0");
        mViewModel.sign();
        mViewModel.inputNumber("4");
        mViewModel.equals();
        Assert.assertEquals(-94d, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void deviceByZeroInEquals() {
        mViewModel.setup(BigDecimal.TEN, mCurrency, false, NegativeSignUsage.DontCare);
        mViewModel.devide();
        mViewModel.inputNumber("0");
        mViewModel.equals();
        Assert.assertEquals(0d, mViewModel.getCurrentNumber().doubleValue());
    }

    @Test
    public void clearOperation() {
        mViewModel.setup(BigDecimal.TEN, mCurrency, false, NegativeSignUsage.DontCare);
        mViewModel.plus();
        mViewModel.inputNumber("1");
        mViewModel.inputNumber("0");
        mViewModel.sign();
        mViewModel.inputNumber("4");
        mViewModel.clear();
        Assert.assertEquals(0d, mViewModel.getCurrentNumber().doubleValue());
        Assert.assertEquals("", mViewModel.getHistory());
    }

    @Test
    public void longFraction() {
        mViewModel.inputNumber("4");
        mViewModel.inputNumber("7");
        mViewModel.separator();
        mViewModel.inputNumber("1");
        mViewModel.inputNumber("2");
        mViewModel.inputNumber("3");
        mViewModel.inputNumber("4");
        mViewModel.inputNumber("5");
        mViewModel.plus();
        Assert.assertEquals("47.12345 + ", mViewModel.getHistory());
        mViewModel.inputNumber("1");
        mViewModel.equals();
        Assert.assertEquals(48.12345d, mViewModel.getCurrentNumber().doubleValue());
    }

}
