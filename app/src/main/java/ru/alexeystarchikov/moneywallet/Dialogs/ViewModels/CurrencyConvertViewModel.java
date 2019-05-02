package ru.alexeystarchikov.moneywallet.Dialogs.ViewModels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.math.BigDecimal;
import java.math.MathContext;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.CurrencyDao;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;

public class CurrencyConvertViewModel extends ViewModel {
    @Inject
    CurrencyConvertViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
    }

    public void init(BigDecimal sourceAmount, int sourceCurrencyId, int destCurrencyId) {
        mSourceAmount = sourceAmount;
        mDestAmount = sourceAmount;
        mSourceId = sourceCurrencyId;
        mDestId = destCurrencyId;

        CurrencyDao dao = mDatabase.getCurrencyDao();
        mSourceCurrency = dao.get(mSourceId);
        mDestCurrency = dao.get(mDestId);
        mSourceCurrencyTitle.postValue(mSourceCurrency.getName() + ", " + mSourceCurrency.getSuffix());
        mDestCurrencyTitle.postValue(mDestCurrency.getName() + ", " + mDestCurrency.getSuffix());
        mSourceAmountText.postValue(mSourceAmount.abs().toString());
        mSourceCode.postValue(mSourceCurrency.getISOCode());
        mDestCode.postValue(mDestCurrency.getISOCode());
        double r1 = dao.getRate(sourceCurrencyId).getRate();
        double r2 = dao.getRate(destCurrencyId).getRate();
        MathContext rateMathContext = new MathContext(2 * (!mSourceCurrency.isMain() ? mSourceCurrency.getDigits() : mDestCurrency.getDigits()));
        if (mSourceCurrency.isMain() || mDestCurrency.isMain()) {
            mCurrencyCode.postValue(!mSourceCurrency.isMain() ? mSourceCurrency.getISOCode() : mDestCurrency.getISOCode());
            mExchangeCode.postValue(!mSourceCurrency.isMain() ? mDestCurrency.getISOCode() : mSourceCurrency.getISOCode());
            mExchangeRate = BigDecimal.valueOf(!mSourceCurrency.isMain() ? r1 : r2).round(rateMathContext);
            mRevertRate = mSourceCurrency.isMain();
        } else {
            mCurrencyCode.postValue(mSourceCurrency.getISOCode());
            mExchangeCode.postValue(mDestCurrency.getISOCode());
            mExchangeRate = BigDecimal.valueOf(r1 / r2).round(rateMathContext);
            mRevertRate = false;
        }
        mExchangeRateText.postValue(mExchangeRate.toString());
        MathContext mathContext = new MathContext(mDestCurrency.getDigits());
        mDestAmount = mRevertRate
                ? mSourceAmount.divide(mExchangeRate, mathContext)
                : mSourceAmount.multiply(mExchangeRate);
        mDestAmountText.postValue(mDestAmount.abs().toString());
        mDestAmountLiveData.postValue(mDestAmount);
    }

    private MoneyWalletDatabase mDatabase;
    private BigDecimal mSourceAmount;
    private BigDecimal mDestAmount;
    private BigDecimal mExchangeRate;
    private boolean mRevertRate;
    private int mSourceId;
    private int mDestId;
    private Currency mSourceCurrency;
    private Currency mDestCurrency;

    //Bref info
    private MutableLiveData<String> mSourceCurrencyTitle = new MutableLiveData<>();
    private MutableLiveData<String> mDestCurrencyTitle = new MutableLiveData<>();
    //Left currency info
    private MutableLiveData<String> mCurrencyCode = new MutableLiveData<>();
    //Right currency info
    private MutableLiveData<String> mExchangeRateText = new MutableLiveData<>();
    private MutableLiveData<String> mExchangeCode = new MutableLiveData<>();
    //Source amount info
    private MutableLiveData<String> mSourceAmountText = new MutableLiveData<>();
    private MutableLiveData<String> mSourceCode = new MutableLiveData<>();
    //Result amount info
    private MutableLiveData<BigDecimal> mDestAmountLiveData = new MutableLiveData<>();
    private MutableLiveData<String> mDestAmountText = new MutableLiveData<>();
    private MutableLiveData<String> mDestCode = new MutableLiveData<>();

    public void updateRate(String value) {
        double rate;
        try {
            rate = Double.parseDouble(value);
        } catch (NumberFormatException e1) {
            value = value.replace(",", ".");
            try {
                rate = Double.parseDouble(value);
            } catch (NumberFormatException e2) {
                value = value.replace(".", ",");
                try {
                    rate = Double.parseDouble(value);
                } catch (NumberFormatException e3) {
                    rate = 1;
                }
            }
        }

        if (Math.abs(rate - mExchangeRate.doubleValue()) > 1e-6) {
            mExchangeRate = BigDecimal.valueOf(rate);
            mExchangeRateText.postValue(mExchangeRate.toString());
            MathContext mathContext = new MathContext(mDestCurrency.getDigits());
            mDestAmount = mRevertRate
                    ? mSourceAmount.divide(mExchangeRate, mathContext)
                    : mSourceAmount.multiply(mExchangeRate);
            mDestAmountText.postValue(mDestAmount.abs().toString());
            mDestAmountLiveData.postValue(mDestAmount);
        }
    }

    public void updateAmount(String value) {
        double amount;
        try {
            amount = Double.parseDouble(value);
        } catch (NumberFormatException e1) {
            value = value.replace(",", ".");
            try {
                amount = Double.parseDouble(value);
            } catch (NumberFormatException e2) {
                value = value.replace(".", ",");
                try {
                    amount = Double.parseDouble(value);
                } catch (NumberFormatException e3) {
                    amount = 1;
                }
            }
        }

        if (Math.abs(amount - mDestAmount.abs().doubleValue()) > 1e-6) {
            mDestAmount = BigDecimal.valueOf(amount);
            if (mSourceAmount.compareTo(BigDecimal.ZERO) < 0) {
                mDestAmount = mDestAmount.negate();
            }
            mDestAmountText.postValue(mDestAmount.abs().toString());
            mDestAmountLiveData.postValue(mDestAmount);

            MathContext mathContext = new MathContext(mDestCurrency.getDigits() * 2);
            mExchangeRate = mRevertRate
                    ? mSourceAmount.divide(mDestAmount, mathContext).abs()
                    : mDestAmount.divide(mSourceAmount, mathContext).abs();
            mExchangeRateText.postValue(mExchangeRate.toString());
        }
    }

    public LiveData<String> sourceCurrencyTitle() {
        return mSourceCurrencyTitle;
    }

    public LiveData<String> destCurrencyTitle() {
        return mDestCurrencyTitle;
    }

    public LiveData<String> sourceAmountText() {
        return mSourceAmountText;
    }

    public LiveData<String> sourceCode() {
        return mSourceCode;
    }

    public LiveData<String> currencyCode() {
        return mCurrencyCode;
    }

    public LiveData<String> rateText() {
        return mExchangeRateText;
    }

    public LiveData<String> rateCode() {
        return mExchangeCode;
    }

    public LiveData<BigDecimal> destAmount() {
        return mDestAmountLiveData;
    }

    public LiveData<String> destAmountText() {
        return mDestAmountText;
    }

    public LiveData<String> destCode() {
        return mDestCode;
    }
}
