package ru.alexeystarchikov.moneywallet.ViewModels;

import android.app.Application;
import android.arch.lifecycle.AndroidViewModel;
import android.arch.lifecycle.LiveDataReactiveStreams;
import android.arch.lifecycle.ViewModel;
import android.support.annotation.NonNull;
import android.support.v7.app.AppCompatActivity;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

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

    private BigDecimal mCurrentNumber = BigDecimal.ZERO;
    private int mDigits = 0;
    private int mFracs = 0;
    private boolean mHasFracs = false;

    public void setup(BigDecimal amount, Currency currency, boolean isNegative, NegativeSignUsage signUsage) {
        mAmount = amount;
        mCurrency = currency;
        mIsNegative = isNegative || amount.compareTo(BigDecimal.ZERO) < 0;
        mSignUsage = signUsage;
    }

    public void inputNumber(String digit) {
        int number = Integer.valueOf(digit);
        if (mDigits++ > 0) {
            mCurrentNumber = new BigDecimal(mCurrentNumber.unscaledValue()).multiply(BigDecimal.TEN);
        }
        mCurrentNumber = mCurrentNumber.add(BigDecimal.valueOf(number));
        if (mHasFracs) {
            ++mFracs;
            mCurrentNumber = BigDecimal.valueOf(mCurrentNumber.longValue(), mFracs);
        }
    }

    public void separator() {
        if (!mHasFracs) {
            mHasFracs = true;
        }
    }

    public void back() {
        if (mDigits > 0) {
            --mDigits;
            if (mHasFracs) {
                if (mFracs > 0) {
                    mCurrentNumber = new BigDecimal(mCurrentNumber.unscaledValue().divide(BigInteger.TEN), --mFracs);
                } else {
                    mCurrentNumber = new BigDecimal(mCurrentNumber.unscaledValue().divide(BigInteger.TEN));
                    mHasFracs = false;
                }
            } else {
                mCurrentNumber = new BigDecimal(mCurrentNumber.unscaledValue().divide(BigInteger.TEN));
            }
        }
    }

    public BigDecimal getCurrentNumber() {
        return mCurrentNumber;
    }
}
