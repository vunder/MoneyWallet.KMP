package ru.alexeystarchikov.moneywallet.ViewModels;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;

import java.math.BigDecimal;

import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.NegativeSignUsage;

public class AmountViewModelUnitTest {

    private AmountViewModel viewModel;
    private Currency currency;

    @Rule
    public TestRule rule = new InstantTaskExecutorRule();

    @Before
    public void setup() {
        viewModel = new AmountViewModel();
        currency = new Currency();
        currency.setDigits(2);
        viewModel.setup(BigDecimal.ZERO, currency, false, NegativeSignUsage.DontCare);
    }

    @Test
    public void shouldReturn524() {
        viewModel.inputNumber("5");
        viewModel.inputNumber("2");
        viewModel.inputNumber("4");
        Assert.assertEquals(524d, viewModel.getCurrentNumber().doubleValue(), 0);
    }

    @Test
    public void shouldReturn524Too() {
        viewModel.inputNumber("5");
        viewModel.inputNumber("2");
        viewModel.inputNumber("4");
        viewModel.separator();
        Assert.assertEquals(524d, viewModel.getCurrentNumber().doubleValue(), 0);
    }

    @Test
    public void shouldReturn524_1() {
        viewModel.inputNumber("5");
        viewModel.inputNumber("2");
        viewModel.inputNumber("4");
        viewModel.separator();
        viewModel.inputNumber("1");
        Assert.assertEquals(524.1, viewModel.getCurrentNumber().doubleValue(), 0.01);
    }

    @Test
    public void shouldReturn123_456() {
        viewModel.inputNumber("1");
        viewModel.inputNumber("2");
        viewModel.inputNumber("3");
        viewModel.separator();
        viewModel.inputNumber("4");
        viewModel.inputNumber("5");
        viewModel.inputNumber("6");
        Assert.assertEquals(123.456, viewModel.getCurrentNumber().doubleValue(), 1e-4);
    }

    @Test
    public void shouldReturn583839_5831() {
        viewModel.inputNumber("5");
        viewModel.inputNumber("8");
        viewModel.inputNumber("3");
        viewModel.inputNumber("8");
        viewModel.inputNumber("3");
        viewModel.inputNumber("9");
        viewModel.separator();
        viewModel.inputNumber("5");
        viewModel.inputNumber("8");
        viewModel.inputNumber("3");
        viewModel.inputNumber("1");
        Assert.assertEquals(583839.5831, viewModel.getCurrentNumber().doubleValue(), 1e-5);
    }

    @Test
    public void shouldReturn123_456_del_del_del() {
        viewModel.inputNumber("1");
        viewModel.inputNumber("2");
        viewModel.inputNumber("3");
        viewModel.separator();
        viewModel.inputNumber("4");
        viewModel.inputNumber("5");
        viewModel.inputNumber("6");
        viewModel.back();
        viewModel.back();
        viewModel.back();
        Assert.assertEquals(123d, viewModel.getCurrentNumber().doubleValue(), 0);
    }

    @Test
    public void shouldReturn123_456_del_del_del_1() {
        viewModel.inputNumber("1");
        viewModel.inputNumber("2");
        viewModel.inputNumber("3");
        viewModel.separator();
        viewModel.inputNumber("4");
        viewModel.inputNumber("5");
        viewModel.inputNumber("6");
        viewModel.back();
        viewModel.back();
        viewModel.back();
        viewModel.inputNumber("1");
        Assert.assertEquals(123.1, viewModel.getCurrentNumber().doubleValue(), 1e-2);
    }

    @Test
    public void shouldReturn123_456_del_del_del_del() {
        viewModel.inputNumber("1");
        viewModel.inputNumber("2");
        viewModel.inputNumber("3");
        viewModel.separator();
        viewModel.inputNumber("4");
        viewModel.inputNumber("5");
        viewModel.inputNumber("6");
        viewModel.back();
        viewModel.back();
        viewModel.back();
        viewModel.back();
        Assert.assertEquals(12d, viewModel.getCurrentNumber().doubleValue(), 0);
    }

    @Test
    public void shouldReturn123_456_del_del_del_del_1() {
        viewModel.inputNumber("1");
        viewModel.inputNumber("2");
        viewModel.inputNumber("3");
        viewModel.separator();
        viewModel.inputNumber("4");
        viewModel.inputNumber("5");
        viewModel.inputNumber("6");
        viewModel.back();
        viewModel.back();
        viewModel.back();
        viewModel.back();
        viewModel.inputNumber("1");
        Assert.assertEquals(121d, viewModel.getCurrentNumber().doubleValue(), 0);
    }

    @Test
    public void replacingOperations() {
        viewModel.inputNumber("1");
        viewModel.inputNumber("2");
        viewModel.inputNumber("3");
        viewModel.plus();
        viewModel.minus();
        //Assert.assertEquals("123 - ", viewModel.history());
        viewModel.multiply();
        //Assert.assertEquals("123 × ", viewModel.history());
        viewModel.devide();
        //Assert.assertEquals("123 ÷ ", viewModel.history());
        Assert.assertEquals("123 + 123 - 246 × 0 ÷ ", viewModel.getHistory());
    }

    @Test
    public void number_after_operation() {
        viewModel.inputNumber("1");
        viewModel.inputNumber("0");
        viewModel.inputNumber("1");
        viewModel.plus();
        viewModel.inputNumber("4");
        viewModel.inputNumber("2");
        viewModel.separator();
        viewModel.inputNumber("1");
        Assert.assertEquals("101 + ", viewModel.getHistory());
        Assert.assertEquals(42.1, viewModel.getCurrentNumber().doubleValue(), 1e-2);
    }

    @Test
    public void plus_operation() {
        viewModel.setup(BigDecimal.ZERO, currency, false, NegativeSignUsage.DontCare);
        viewModel.inputNumber("1");
        viewModel.inputNumber("0");
        viewModel.inputNumber("1");
        viewModel.plus();
        viewModel.inputNumber("4");
        viewModel.inputNumber("2");
        viewModel.separator();
        viewModel.inputNumber("1");
        viewModel.equals();
        Assert.assertEquals(143.1, viewModel.getCurrentNumber().doubleValue(), 1e-2);
        Assert.assertEquals("", viewModel.getHistory());
    }

    @Test
    public void plus_minus_operations() {
        viewModel.setup(BigDecimal.ZERO, currency, false, NegativeSignUsage.DontCare);
        viewModel.inputNumber("1");
        viewModel.plus();
        viewModel.inputNumber("2");
        viewModel.plus();
        viewModel.inputNumber("3");
        viewModel.minus();
        viewModel.inputNumber("1");
        viewModel.inputNumber("0");
        viewModel.plus();
        viewModel.inputNumber("1");
        viewModel.inputNumber("5");
        viewModel.separator();
        viewModel.inputNumber("1");
        viewModel.equals();
        Assert.assertEquals(11.1, viewModel.getCurrentNumber().doubleValue(), 1e-2);
    }

    @Test
    public void inputingNegative() {
        viewModel.setup(BigDecimal.TEN, currency, true, NegativeSignUsage.DontCare);
        viewModel.inputNumber("3");
        viewModel.multiply();
        viewModel.inputNumber("2");
        Assert.assertEquals("-3 × ", viewModel.getHistory());
        viewModel.equals();
        Assert.assertEquals(-6d, viewModel.getCurrentNumber().doubleValue(), 0);
    }

    @Test
    public void startsFromTen() {
        viewModel.setup(BigDecimal.TEN, currency, false, NegativeSignUsage.DontCare);
        viewModel.minus();
        viewModel.inputNumber("3");
        viewModel.multiply();
        viewModel.inputNumber("2");
        Assert.assertEquals("10 - 3 × ", viewModel.getHistory());
        viewModel.equals();
        Assert.assertEquals(14d, viewModel.getCurrentNumber().doubleValue(), 0);
    }

    @Test
    public void changingSign() {
        viewModel.setup(BigDecimal.TEN, currency, false, NegativeSignUsage.DontCare);
        viewModel.plus();
        viewModel.inputNumber("1");
        viewModel.inputNumber("0");
        viewModel.sign();
        viewModel.inputNumber("4");
        viewModel.equals();
        Assert.assertEquals(-94d, viewModel.getCurrentNumber().doubleValue(), 0);
    }

    @Test
    public void deviceByZeroInEquals() {
        viewModel.setup(BigDecimal.TEN, currency, false, NegativeSignUsage.DontCare);
        viewModel.devide();
        viewModel.inputNumber("0");
        viewModel.equals();
        Assert.assertEquals(0d, viewModel.getCurrentNumber().doubleValue(), 0);
    }

    @Test
    public void clearOperation() {
        viewModel.setup(BigDecimal.TEN, currency, false, NegativeSignUsage.DontCare);
        viewModel.plus();
        viewModel.inputNumber("1");
        viewModel.inputNumber("0");
        viewModel.sign();
        viewModel.inputNumber("4");
        viewModel.clear();
        Assert.assertEquals(0d, viewModel.getCurrentNumber().doubleValue(), 0);
        Assert.assertEquals("", viewModel.getHistory());
    }

    @Test
    public void longFraction() {
        viewModel.inputNumber("4");
        viewModel.inputNumber("7");
        viewModel.separator();
        viewModel.inputNumber("1");
        viewModel.inputNumber("2");
        viewModel.inputNumber("3");
        viewModel.inputNumber("4");
        viewModel.inputNumber("5");
        viewModel.plus();
        Assert.assertEquals("47.12345 + ", viewModel.getHistory());
        viewModel.inputNumber("1");
        viewModel.equals();
        Assert.assertEquals(48.12345d, viewModel.getCurrentNumber().doubleValue(), 1e-6);
    }

    @Test
    public void backAfterSetup() {
        viewModel.setup(BigDecimal.valueOf(144.55), currency, false, NegativeSignUsage.DontCare);
        viewModel.back();
        viewModel.back();
        viewModel.separator();
        viewModel.inputNumber("3");
        Assert.assertEquals(144.3d, viewModel.getCurrentNumber().doubleValue(), 1e-2);
    }

    @Test
    public void operationsAfterEquals() {
        viewModel.inputNumber("1");
        viewModel.inputNumber("0");
        viewModel.minus();
        viewModel.inputNumber("3");
        viewModel.equals();
        viewModel.plus();
        Assert.assertEquals("7 + ", viewModel.getHistory());
        viewModel.inputNumber("3");
        viewModel.equals();
        Assert.assertEquals(10d, viewModel.getCurrentNumber().doubleValue(), 0);
    }

    @Test
    public void crashOnMinusAfterReset() {
        viewModel.inputNumber("1");
        viewModel.inputNumber("0");
        viewModel.minus();
        viewModel.inputNumber("3");
        viewModel.plus();
        viewModel.clear();
        viewModel.inputNumber("2");
        viewModel.inputNumber("6");
        viewModel.separator();
        viewModel.inputNumber("0");
        viewModel.minus();
        Assert.assertEquals("26.0 - ", viewModel.getHistory());
        Assert.assertEquals(26d, viewModel.getCurrentNumber().doubleValue(), 0);
    }

    @Test
    public void crashOnClear() {
        viewModel.inputNumber("7");
        viewModel.inputNumber("6");
        viewModel.inputNumber("9");
        viewModel.minus();
        viewModel.sign();
        viewModel.inputNumber("6");
        viewModel.separator();
        viewModel.devide();
        viewModel.inputNumber("1");
        viewModel.inputNumber("9");
        viewModel.inputNumber("0");
        viewModel.inputNumber("5");
        viewModel.inputNumber("8");
        viewModel.inputNumber("3");
        viewModel.multiply();
        viewModel.clear();
        viewModel.clear();
        viewModel.equals();
        Assert.assertEquals("", viewModel.getHistory());
        Assert.assertEquals(0d, viewModel.getCurrentNumber().doubleValue(), 0);

    }

    @Test
    public void deleteAfterSomeCalculations() {
        viewModel.inputNumber("5");
        viewModel.inputNumber("2");
        viewModel.devide();
        viewModel.inputNumber("2");
        viewModel.plus();
        viewModel.inputNumber("1");
        viewModel.inputNumber("2");
        viewModel.inputNumber("3");
        viewModel.inputNumber("4");
        viewModel.back();
        viewModel.back();
        viewModel.separator();
        viewModel.inputNumber("9");
        viewModel.inputNumber("8");
        Assert.assertEquals(12.98d, viewModel.getCurrentNumber().doubleValue(), 1e-3);
    }

    @Test
    public void fullNumberDeleteInCalculation() {
        viewModel.inputNumber("1");
        viewModel.inputNumber("0");
        viewModel.inputNumber("0");
        viewModel.plus();
        viewModel.inputNumber("5");
        viewModel.inputNumber("0");
        viewModel.back();
        viewModel.back();
        viewModel.inputNumber("1");
        viewModel.inputNumber("2");
        viewModel.equals();
        Assert.assertEquals(112d, viewModel.getCurrentNumber().doubleValue(), 0);
    }

    @Test
    public void fullNumberDeleteInCalculation1() {
        viewModel.inputNumber("1");
        viewModel.inputNumber("0");
        viewModel.inputNumber("0");
        viewModel.plus();
        viewModel.inputNumber("5");
        viewModel.inputNumber("1");
        viewModel.back();
        viewModel.back();
        viewModel.inputNumber("1");
        viewModel.inputNumber("2");
        viewModel.equals();
        Assert.assertEquals(112d, viewModel.getCurrentNumber().doubleValue(), 0);
    }

    @Test
    public void shouldResetAfterEqual() {
        viewModel.inputNumber("1");
        viewModel.inputNumber("0");
        viewModel.separator();
        viewModel.inputNumber("5");
        viewModel.devide();
        viewModel.inputNumber("2");
        viewModel.equals();
        viewModel.inputNumber("1");
        Assert.assertEquals(1d, viewModel.getCurrentNumber().doubleValue(), 0);
    }

    @Test
    public void shouldRoundAfterDevice() {
        currency.setDigits(1);
        viewModel.setup(BigDecimal.ZERO, currency, false, NegativeSignUsage.DontCare);

        viewModel.inputNumber("8");
        viewModel.separator();
        viewModel.inputNumber("5");
        viewModel.devide();
        viewModel.inputNumber("4");
        viewModel.equals(); //2.125
        Assert.assertEquals(2.1d, viewModel.getCurrentNumber().doubleValue(), 1e-2);
    }

    @Test
    public void shouldCalculateAfterMultipleOnPoint() {
        viewModel.setup(BigDecimal.ZERO, currency, false, NegativeSignUsage.DontCare);

        viewModel.inputNumber("1");
        viewModel.inputNumber("0");
        viewModel.multiply();
        viewModel.separator();
        viewModel.inputNumber("5");
        viewModel.equals();
        Assert.assertEquals(5d, viewModel.getCurrentNumber().doubleValue(), 1e-2);
    }

    @Test
    public void shouldGetFloatAfterSeparator() {
        viewModel.setup(BigDecimal.ZERO, currency, false, NegativeSignUsage.DontCare);

        viewModel.separator();
        viewModel.inputNumber("1");
        viewModel.inputNumber("7");

        Assert.assertEquals(0.17d, viewModel.getCurrentNumber().doubleValue(), 1e-2);
    }

}
