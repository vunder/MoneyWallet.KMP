package ru.alexeystarchikov.moneywallet.ViewModels;

import android.app.Application;
import android.arch.lifecycle.AndroidViewModel;
import android.arch.lifecycle.LiveDataReactiveStreams;
import android.arch.lifecycle.ViewModel;
import android.support.annotation.NonNull;
import android.support.v7.app.AppCompatActivity;

import java.math.BigDecimal;

import javax.inject.Inject;

import io.reactivex.Observable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.NegativeSignUsage;


public class AmountViewModel extends ViewModel {

    @Inject
    AmountViewModel() {
    }

    private BigDecimal mAmount;
    private Currency mCurrency;
    private boolean mIsNegative;
    private NegativeSignUsage mSignUsage;
    private BigDecimal mCurrentSum;
    private BigDecimal mPrevNumber;

    public void setup(BigDecimal amount, Currency currency, boolean isNegative, NegativeSignUsage signUsage) {
        mAmount = amount;
        mCurrency = currency;
        mIsNegative = isNegative || amount.compareTo(BigDecimal.ZERO) < 0;
        mSignUsage = signUsage;
    }

}
