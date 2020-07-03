package ru.alexeystarchikov.moneywallet.ViewModels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.NegativeSignUsage;
import ru.alexeystarchikov.moneywallet.StringUtils;

public class AmountViewModel extends ViewModel {

    @Inject
    AmountViewModel() {
    }

    private BigDecimal mAmount = null;
    private Currency mCurrency;
    private boolean mIsNegative = false;

    private BigDecimal mCurrentNumber = BigDecimal.ZERO;
    private int mDigits = 0;
    private int mFraction = 0;
    private boolean mHasFraction = false;
    private StringBuilder mHistory = new StringBuilder();
    private String mOperation = "";
    private boolean mStartInput = true;

    //RxJava sources
    private MutableLiveData<String> mCurrentNumberSubject = new MutableLiveData<>();
    private MutableLiveData<String> mHistorySubject = new MutableLiveData<>();

    public void setup(BigDecimal amount, Currency currency, boolean isNegative, NegativeSignUsage signUsage) {
        mAmount = null;
        mCurrency = currency;
        mIsNegative = isNegative || amount.compareTo(BigDecimal.ZERO) < 0;
        mCurrentNumber = amount;
        if (amount.compareTo(BigDecimal.ZERO) != 0) {
            mDigits = mCurrentNumber.unscaledValue().toString().length();
            mFraction = mCurrentNumber.scale();
        } else {
            mDigits = 0;
            mFraction = 0;
        }
        mHasFraction = mFraction > 0;
        mHistory = new StringBuilder();
        mOperation = "";
        mStartInput = true;
        raiseCurrentNumber();
        raiseHistory();
    }

    public void inputNumber(String digit) {
        if (mStartInput) {
            mCurrentNumber = BigDecimal.ZERO;
            mDigits = 0;
            mFraction = 0;
            mHasFraction = false;
            mStartInput = false;
            if (mHistory.length() > 0) {
                mIsNegative = false;
            }
        }
        int number = Integer.parseInt(digit);
        if (mDigits > 0) {
            mCurrentNumber = new BigDecimal(mCurrentNumber.unscaledValue()).multiply(BigDecimal.TEN);
        }
        if (mDigits > 0 || number != 0)
            ++mDigits;
        if (number != 0) {
            mCurrentNumber = mIsNegative ?
                    mCurrentNumber.subtract(BigDecimal.valueOf(number)) :
                    mCurrentNumber.add(BigDecimal.valueOf(number));
        }
        if (mHasFraction) {
            ++mFraction;
            mCurrentNumber = BigDecimal.valueOf(mCurrentNumber.longValue(), mFraction);
        }
        raiseCurrentNumber();
    }

    public void separator() {
        if (!mHasFraction) {
            mHasFraction = true;
            if (/*!StringUtils.isEmpty(mOperation) &&*/ mStartInput) {
                mStartInput = false;
                mCurrentNumber = BigDecimal.ZERO;
                if (mHistory.length() > 0) {
                    mIsNegative = false;
                }
                raiseCurrentNumber();
            }
        }
    }

    //"Backspace" operation
    public void back() {
        if ((!mStartInput || StringUtils.isEmpty(mOperation)) && mDigits > 0) {
            mStartInput = false;
            --mDigits;
            if (mHasFraction) {
                if (mFraction > 0) {
                    mCurrentNumber = new BigDecimal(mCurrentNumber.unscaledValue().divide(BigInteger.TEN), --mFraction);
                } else {
                    mCurrentNumber = new BigDecimal(mCurrentNumber.unscaledValue().divide(BigInteger.TEN));
                    mHasFraction = false;
                }
            } else {
                mCurrentNumber = new BigDecimal(mCurrentNumber.unscaledValue().divide(BigInteger.TEN));
            }
            raiseCurrentNumber();
        }
    }

    //"Plus" operation
    public void plus() {
        operation("+");
    }

    //"Minus" operation
    public void minus() {
        operation("-");
    }

    //"Multiply" operation
    public void multiply() {
        operation("×");
    }

    //"Divide" operation
    public void divide() {
        operation("÷");
    }

    //"Equals" operation
    public void equals() {
        if (calculate()) {
            mCurrentNumber = mAmount;
            mAmount = null;
            mDigits = mCurrentNumber.unscaledValue().toString().length();
            mFraction = mCurrentNumber.scale();
            mHasFraction = mFraction > 0;
            mHistory = new StringBuilder();
            mStartInput = true;
            raiseCurrentNumber();
            raiseHistory();
        }
    }

    //"Change sign" operation
    public void sign() {
        mIsNegative = !mIsNegative;
        mCurrentNumber = mCurrentNumber.negate();
        raiseCurrentNumber();
    }

    //"Clear" operation
    public void reset() {
        mAmount = null;
        mCurrentNumber = BigDecimal.ZERO;
        mDigits = 0;
        mFraction = 0;
        mHasFraction = false;
        mStartInput = true;
        mHistory = new StringBuilder();
        mOperation = "";
        raiseCurrentNumber();
        raiseHistory();
    }

    private void operation(String operation) {
        if (mAmount != null) {
            if (!calculate())
                return;
        } else {
            mAmount = mCurrentNumber;
        }
        if (!StringUtils.isEmpty(mOperation)) {
            //Already pressed some operation. Just replacing it
            mHistory.delete(mHistory.length() - 3, mHistory.length());
        } else {
            //There were no operations
            mHistory.append(mCurrentNumber);
        }
        mCurrentNumber = mAmount;
        mHistory.append(" ").append(operation).append(" ");
        mOperation = operation;
        mStartInput = true;
        raiseCurrentNumber();
        raiseHistory();
    }

    private boolean calculate() {
        if (!StringUtils.isEmpty(mOperation)) {
            switch (mOperation) {
                case "+":
                    mAmount = mAmount.add(mCurrentNumber);
                    break;
                case "-":
                    mAmount = mAmount.subtract(mCurrentNumber);
                    break;
                case "×":
                    mAmount = mAmount.multiply(mCurrentNumber);
                    break;
                case "÷":
                    if (mCurrentNumber.compareTo(BigDecimal.ZERO) == 0) {
                        return false;
                    }

                    mAmount = mAmount.divide(mCurrentNumber, MathContext.DECIMAL128);
                    if (mAmount.scale() > mCurrency.getDigits() * 2) {
                        mAmount = mAmount.setScale(mCurrency.getDigits() * 2, RoundingMode.HALF_EVEN);
                    }
                    break;
            }
            mOperation = "";
            return true;
        }
        return false;
    }

    public BigDecimal getCurrentNumber() {
        return mCurrentNumber;
    }

    private void raiseHistory() {
        mHistorySubject.postValue(mHistory.toString());
    }

    public LiveData<String> history() {
        return mHistorySubject;
    }

    String getHistory() {
        return mHistory.toString();
    }

    private void raiseCurrentNumber() {
        mCurrentNumberSubject.postValue(mCurrentNumber.toString());
    }

    public LiveData<String> currentNumber() {
        return mCurrentNumberSubject;
    }

}
