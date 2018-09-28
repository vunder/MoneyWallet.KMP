package ru.alexeystarchikov.moneywallet.ViewModels;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import junit.framework.Assert;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;

public class LoanCalculatorViewModelUnitTest {

    private LoanCalculatorViewModel viewModel;

    @Rule
    public TestRule rule = new InstantTaskExecutorRule();

    @Before
    public void setup() {
        viewModel = new LoanCalculatorViewModel();
    }

    @Test
    public void calculation() {
        viewModel.setLoadAmount(10000);
        viewModel.setMonths(100);
        viewModel.setYearlyPercent(10);
        Assert.assertEquals(147.78d, viewModel.getPayment(), 1e-2);
        Assert.assertEquals(4778d, viewModel.getPrice(), 1e-0);
        Assert.assertEquals(100, viewModel.getChartData().size());
    }

}
