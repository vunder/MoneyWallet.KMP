package ru.alexeystarchikov.moneywallet.ViewModels;

import junit.framework.Assert;

import org.junit.Before;
import org.junit.Test;

public class AmountViewModelUnitTest {

    private AmountViewModel mViewModel;

    @Before
    public void setup() {
        mViewModel = new AmountViewModel();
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
        Assert.assertEquals("123 + ", mViewModel.history());
        mViewModel.minus();
        Assert.assertEquals("123 - ", mViewModel.history());
        mViewModel.multiply();
        Assert.assertEquals("123 × ", mViewModel.history());
        mViewModel.devide();
        Assert.assertEquals("123 ÷ ", mViewModel.history());
    }
}
