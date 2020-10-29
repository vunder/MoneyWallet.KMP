package ru.alexeystarchikov.moneywallet.Dialogs.ViewModels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.CurrencyDao;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.services.CurrencyListService;

public class CurrencyConvertViewModel extends ViewModel {
    @Inject
    CurrencyConvertViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
    }

    public void init(BigDecimal sourceAmount, int sourceCurrencyId, int destCurrencyId) {
        mSourceAmount = sourceAmount;
        mDestAmount = sourceAmount;

        CurrencyDao dao = mDatabase.getCurrencyDao();
        Currency sourceCurrency = dao.get(sourceCurrencyId);
        mDestCurrency = dao.get(destCurrencyId);
        mSourceCurrencyTitle.postValue(sourceCurrency.getName() + ", " + sourceCurrency.getSuffix());
        mDestCurrencyTitle.postValue(mDestCurrency.getName() + ", " + mDestCurrency.getSuffix());
        mSourceAmountText.postValue(mSourceAmount.abs().toString());
        mSourceCode.postValue(sourceCurrency.getIsoCode());
        mDestCode.postValue(mDestCurrency.getIsoCode());
        Double rate1 = dao.getRate(sourceCurrencyId).getRate();
        double r1 = rate1 != null ? rate1 : 1;
        Double rate2 = dao.getRate(destCurrencyId).getRate();
        double r2 = rate2 != null ? rate2 : 1;
        int digits = 2 * (!sourceCurrency.isMain() ? sourceCurrency.getDigits() : mDestCurrency.getDigits());
        if (sourceCurrency.isMain() || mDestCurrency.isMain()) {
            mCurrencyCode.postValue(!sourceCurrency.isMain() ? sourceCurrency.getIsoCode() : mDestCurrency.getIsoCode());
            mExchangeCode.postValue(!sourceCurrency.isMain() ? mDestCurrency.getIsoCode() : sourceCurrency.getIsoCode());
            mExchangeRate = BigDecimal.valueOf(!sourceCurrency.isMain() ? r1 : r2);
            mRevertRate = sourceCurrency.isMain();
        } else {
            mCurrencyCode.postValue(sourceCurrency.getIsoCode());
            mExchangeCode.postValue(mDestCurrency.getIsoCode());
            mExchangeRate = BigDecimal.valueOf(r1 / r2);
            mRevertRate = false;
        }
        mExchangeRate = round(mExchangeRate, digits);
        mExchangeRateText.postValue(String.format(Locale.getDefault(), "%." + mDestCurrency.getDigits() * 2 + "f", mExchangeRate.floatValue()));
        mDestAmount = mRevertRate
            ? (mExchangeRate.compareTo(BigDecimal.ZERO) != 0 ? mSourceAmount.divide(mExchangeRate, MathContext.DECIMAL128) : mSourceAmount)
            : mSourceAmount.multiply(mExchangeRate);
        mDestAmount = round(mDestAmount, mDestCurrency.getDigits());
        mDestAmountText.postValue(String.format(Locale.getDefault(), "%." + mDestCurrency.getDigits() + "f", mDestAmount.abs().floatValue()));
        mDestAmountLiveData.postValue(mDestAmount);
    }

    private MoneyWalletDatabase mDatabase;
    private BigDecimal mSourceAmount;
    private BigDecimal mDestAmount;
    private BigDecimal mExchangeRate;
    private boolean mRevertRate;
    //    private int mSourceId;
//    private int mDestId;
//    private Currency mSourceCurrency;
    private Currency mDestCurrency;

    //Brief info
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
        double rate = parseDouble(value);
        updateRate(rate, false);
    }

    public double parseDouble(String value) {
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
        return rate;
    }

    public void updateRate(CurrencyListService.RateInfo rateInfo) {
        updateRate(mRevertRate ? 1d / rateInfo.getRate() : rateInfo.getRate(), true);
    }

    public void updateRate(double rate) {
        updateRate(mRevertRate ? 1d / rate : rate, true);
    }

    private void updateRate(double rate, boolean raiseRate) {
        if (Math.abs(rate - mExchangeRate.doubleValue()) > 1e-6) {
            mExchangeRate = BigDecimal.valueOf(rate);
            mExchangeRate = round(mExchangeRate, mDestCurrency.getDigits() * 2);
            if (raiseRate) {
                mExchangeRateText.postValue(String.format(Locale.getDefault(), "%." + mDestCurrency.getDigits() * 2 + "f", mExchangeRate.floatValue()));
            }
            mDestAmount = mRevertRate
                ? (mExchangeRate.compareTo(BigDecimal.ZERO) != 0 ? mSourceAmount.divide(mExchangeRate, MathContext.DECIMAL128) : mSourceAmount)
                : mSourceAmount.multiply(mExchangeRate);
            mDestAmount = round(mDestAmount, mDestCurrency.getDigits());
            mDestAmountText.postValue(String.format(Locale.getDefault(), "%." + mDestCurrency.getDigits() + "f", mDestAmount.abs().floatValue()));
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
//            mDestAmountText.postValue(String.format(Locale.getDefault(), "%." + mDestCurrency.getDigits() +"f", mDestAmount.abs().floatValue()));
            mDestAmountLiveData.postValue(mDestAmount);

            mExchangeRate = mRevertRate
                ? (mDestAmount.compareTo(BigDecimal.ZERO) != 0 ? mSourceAmount.divide(mDestAmount, MathContext.DECIMAL128) : mSourceAmount)
                : mDestAmount.divide(mSourceAmount, MathContext.DECIMAL128).abs();
            mExchangeRate = round(mExchangeRate, mDestCurrency.getDigits() * 2);
            mExchangeRateText.postValue(String.format(Locale.getDefault(), "%." + mDestCurrency.getDigits() * 2 + "f", mExchangeRate.floatValue()));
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

    BigDecimal round(BigDecimal value, int decimalPoints) {
        long scaled = value.scaleByPowerOfTen(decimalPoints).longValue();
        return BigDecimal.valueOf(scaled).scaleByPowerOfTen(-decimalPoints).stripTrailingZeros();
    }
}
