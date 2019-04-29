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

    public void init(BigDecimal sourceAmount, BigDecimal destAmount, int sourceCurrencyId, int destCurrencyId) {
        mSourceAmount = sourceAmount;
        mDestAmount = destAmount;
        mSourceId = sourceCurrencyId;
        mDestId = destCurrencyId;

        CurrencyDao dao = mDatabase.getCurrencyDao();
        Currency sourceCurrency = dao.get(mSourceId);
        Currency destCurrency = dao.get(mDestId);
        mSourceCurrencyTitle.postValue(sourceCurrency.getName() + ", " + sourceCurrency.getSuffix());
        mDestCurrencyTitle.postValue(destCurrency.getName() + ", " + destCurrency.getSuffix());
        mSourceAmountText.postValue(mSourceAmount.abs().toString());
        mSourceCode.postValue(sourceCurrency.getISOCode());
        mDestCode.postValue(destCurrency.getISOCode());
        double r1 = dao.getRate(sourceCurrencyId).getRate();
        double r2 = dao.getRate(destCurrencyId).getRate();
        MathContext rateMathContext = new MathContext(2 * (!sourceCurrency.isMain() ? sourceCurrency.getDigits() : destCurrency.getDigits()));
        if (sourceCurrency.isMain() || destCurrency.isMain()) {
            mCurrencyCode.postValue(!sourceCurrency.isMain() ? sourceCurrency.getISOCode() : destCurrency.getISOCode());
            mExchangeCode.postValue(!sourceCurrency.isMain() ? destCurrency.getISOCode() : sourceCurrency.getISOCode());
            mExchangeRate = BigDecimal.valueOf(!sourceCurrency.isMain() ? r1 : r2).round(rateMathContext);
            mRevertRate = sourceCurrency.isMain();
        } else {
            mCurrencyCode.postValue(sourceCurrency.getISOCode());
            mExchangeCode.postValue(destCurrency.getISOCode());
            mExchangeRate = BigDecimal.valueOf(r1 / r2).round(rateMathContext);
            mRevertRate = false;
        }
        mExchangeRateText.postValue(mExchangeRate.toString());
        MathContext mathContext = new MathContext(destCurrency.getDigits());
        mDestAmount = mRevertRate
                ? mSourceAmount.divide(mExchangeRate, mathContext)
                : mSourceAmount.multiply(mExchangeRate);
        mDestAmountText.postValue(mDestAmount.abs().toString());
    }

    private MoneyWalletDatabase mDatabase;
    private BigDecimal mSourceAmount;
    private BigDecimal mDestAmount;
    private BigDecimal mExchangeRate;
    private boolean mRevertRate;
    private int mSourceId;
    private int mDestId;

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
    private MutableLiveData<String> mDestAmountText = new MutableLiveData<>();
    private MutableLiveData<String> mDestCode = new MutableLiveData<>();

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

    public LiveData<String> destAmountText() {
        return mDestAmountText;
    }

    public LiveData<String> destCode() {
        return mDestCode;
    }
}
