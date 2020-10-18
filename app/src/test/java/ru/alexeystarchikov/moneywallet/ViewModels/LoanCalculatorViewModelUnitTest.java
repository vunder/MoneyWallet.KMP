package ru.alexeystarchikov.moneywallet.ViewModels;

import android.app.Application;
import android.content.SharedPreferences;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.preference.PreferenceManager;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.powermock.api.mockito.PowerMockito;
import org.powermock.core.classloader.annotations.PrepareForTest;
import org.powermock.modules.junit4.PowerMockRunner;

import java.util.ArrayList;

import ru.alexeystarchikov.moneywallet.Dao.CurrencyDao;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabaseInternal;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.models.Currency;

import static org.junit.jupiter.api.Assertions.assertEquals;

@RunWith(PowerMockRunner.class)
@PrepareForTest({MoneyWalletDatabase.class, PreferenceManager.class})
public class LoanCalculatorViewModelUnitTest {
    private LoanCalculatorViewModel viewModel;
    private Currency mainCurrency = new Currency();

    @Rule
    public TestRule rule = new InstantTaskExecutorRule();

    @Before
    public void setup() {
        Application applicationMock = Mockito.mock(Application.class);

        CurrencyDao daoMock = Mockito.mock(CurrencyDao.class);
        Mockito.when(daoMock.getMainCurrency()).thenReturn(mainCurrency);

        MoneyWalletDatabaseInternal internalMock = Mockito.mock(MoneyWalletDatabaseInternal.class);
        Mockito.when(internalMock.getCurrencyDao()).thenReturn(daoMock);

        MoneyWalletDatabase databaseMock = new MoneyWalletDatabase(internalMock);

        SharedPreferences preferences = Mockito.mock(SharedPreferences.class);
        PowerMockito.mockStatic(PreferenceManager.class);
        Mockito.when(PreferenceManager.getDefaultSharedPreferences(applicationMock)).thenReturn(preferences);
        Mockito.when(preferences.getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)).thenReturn(true);

        viewModel = new LoanCalculatorViewModel(databaseMock, applicationMock);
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
