package ru.alexeystarchikov.moneywallet.ViewModels;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
        assertEquals(147.78d, viewModel.getPayment(), 1e-2);
        assertEquals(4778d, viewModel.getPrice(), 1e-0);
        assertEquals(100, viewModel.getChartData().size());
    }

}
