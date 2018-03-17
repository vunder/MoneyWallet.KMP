package ru.alexeystarchikov.moneywallet.Dialogs;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.arch.lifecycle.ViewModelProvider;
import android.arch.lifecycle.ViewModelProviders;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.DialogFragment;
import android.support.v7.widget.AppCompatButton;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.text.ParseException;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.ViewModels.AmountViewModel;

public class AmountDialogFragment extends DialogFragment {

    private static final String ARG_AMOUNT = AmountDialogFragment.class.getName() + ".AMOUNT";
    private static final String ARG_CURRENCY_ID = AmountDialogFragment.class.getName() + ".CURRENCY_ID";
    private static final String ARG_IS_NEGATIVE = AmountDialogFragment.class.getName() + ".IS_NEGATIVE";

    private Currency mCurrency;
    private TextView mAmountTextView;
    private TextView mHistoryTextView;
    private AmountDialogListener mAmountDialogListener;
    private boolean mFirstInput;
    private String mText;
    private String mCurrentNumber;
    private String mCalculatorString;
    private boolean mCurrentIsNegative;
    private BigDecimal mPrevNumber;
    private String mCurrentOperation;
    private String mCalculatorHistory;
    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private AmountViewModel mViewModel;

    public enum NegativeSignUsage {
        DontCare,
        PositiveOnly,
        NegativeOnly;
    }

    public interface AmountDialogListener {
        void onAmountInput(BigDecimal amount);
    }

    public void setAmountDialogListener(AmountDialogListener listener) {
        mAmountDialogListener = listener;
    }

    public AmountDialogFragment() {
    }

    public static AmountDialogFragment newInstance(@NotNull BigDecimal amount,
                                                   @NotNull Currency currency,
                                                   boolean isNegative/*,
                                                   NegativeSignUsage usage*/) {
        AmountDialogFragment fragment = new AmountDialogFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_AMOUNT, amount);
        args.putInt(ARG_CURRENCY_ID, currency.getId());
        args.putBoolean(ARG_IS_NEGATIVE, isNegative);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        mViewModel = ViewModelProviders.of(this, mViewModelFactory).get(AmountViewModel.class);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        @SuppressLint("InflateParams") View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_calculator, null, false);
        setupDialog(view, savedInstanceState != null ? savedInstanceState : getArguments());

        return new AlertDialog.Builder(getContext())
                .setPositiveButton(R.string.dialog_ok, (dialogInterface, which) -> {
                    if (mAmountDialogListener != null) {
                        try {
                            mAmountDialogListener.onAmountInput(BigDecimal.valueOf(NumberFormat.getInstance(Locale.getDefault()).parse(getCurrentNumber()).doubleValue()));
                        } catch (ParseException e) {
                            e.printStackTrace();
                        }
                    }
                    dialogInterface.dismiss();
                })
                .setNegativeButton(R.string.dialog_cancel, (dialogInterface, which) -> {
                    dialogInterface.dismiss();
                })
                .setView(view)
                .create();
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putInt(ARG_CURRENCY_ID, mCurrency.getId());
        outState.putBoolean(ARG_IS_NEGATIVE, mCurrentIsNegative);
        try {
            outState.putSerializable(ARG_AMOUNT, BigDecimal.valueOf(NumberFormat.getInstance(Locale.getDefault()).parse(getCurrentNumber()).doubleValue()));
        } catch (ParseException e) {
            e.printStackTrace();
        }
    }

    private char getDecimalSeparator() {
        return DecimalFormatSymbols.getInstance(Locale.getDefault()).getDecimalSeparator();
    }

    private void setupDialog(View dialogView, Bundle bundle) {
        mCurrency = mDatabase
                .getCurrencyDao()
                .get(bundle.getInt(ARG_CURRENCY_ID));
        mAmountTextView = dialogView.findViewById(R.id.dialog_calculator_amount);
        mHistoryTextView = dialogView.findViewById(R.id.dialog_calculator_history);
        BigDecimal amount = (BigDecimal) bundle.getSerializable(ARG_AMOUNT);
        mCalculatorString = "";
        if (bundle.containsKey(ARG_IS_NEGATIVE)) {
            mCurrentIsNegative = bundle.getBoolean(ARG_IS_NEGATIVE, true);
        } else {
            mCurrentIsNegative = (amount.compareTo(BigDecimal.ZERO) <= 0);
        }
        if (mCurrentIsNegative) {
            amount = amount.abs().negate();
        } else {
            amount = amount.abs();
        }
        mPrevNumber = null;
        if (amount.equals(BigDecimal.ZERO)) {
            setCurrentNumber("0");
            mText = "";
        } else {
            String amountText = mCurrency.amountToText(amount, false);
            if (amountText.length() > 0) {
                if (amountText.indexOf(getDecimalSeparator()) >= 0) {
                    while (amountText.endsWith("0")) {
                        amountText = amountText.substring(0, amountText.length() - 1);
                    }
                    if (amountText.indexOf(getDecimalSeparator()) >= 0) {
                        amountText = amountText.substring(0, amountText.length() - 1);
                    }
                }
                setCurrentNumber(amountText);
                mText = mCurrentNumber.replace(String.valueOf(DecimalFormatSymbols.getInstance().getGroupingSeparator()), "");
            } else {
                setCurrentNumber("0");
                mText = "";
            }
        }
        mFirstInput = true;

        View.OnClickListener digitButtonListner = buttonView -> {
            int digit = Integer.parseInt(buttonView.getTag().toString());
            if (digit >= 0 && digit <= 9) {
                if (mFirstInput) {
                    mText = "";
                    mCurrentNumber = "";
                    mFirstInput = false;
                    if (mCalculatorString.length() > 0) {
                        mCurrentIsNegative = false;
                    }
                }
            }
            if (digit == 0 && mCurrentNumber == "0") {
                //Don't allow input 0 when amount=0
                return;
            }
            if (mText.length() > 0) {
                setCurrentNumber(mCurrentNumber + Integer.toString(digit));
            } else {
                setCurrentNumber(Integer.toString(digit));
            }
            mText += Integer.toString(digit);
        };

        dialogView.findViewById(R.id.dialog_calculator_digit0).setOnClickListener(digitButtonListner);
        dialogView.findViewById(R.id.dialog_calculator_digit1).setOnClickListener(digitButtonListner);
        dialogView.findViewById(R.id.dialog_calculator_digit2).setOnClickListener(digitButtonListner);
        dialogView.findViewById(R.id.dialog_calculator_digit3).setOnClickListener(digitButtonListner);
        dialogView.findViewById(R.id.dialog_calculator_digit4).setOnClickListener(digitButtonListner);
        dialogView.findViewById(R.id.dialog_calculator_digit5).setOnClickListener(digitButtonListner);
        dialogView.findViewById(R.id.dialog_calculator_digit6).setOnClickListener(digitButtonListner);
        dialogView.findViewById(R.id.dialog_calculator_digit7).setOnClickListener(digitButtonListner);
        dialogView.findViewById(R.id.dialog_calculator_digit8).setOnClickListener(digitButtonListner);
        dialogView.findViewById(R.id.dialog_calculator_digit9).setOnClickListener(digitButtonListner);
        String d = new String(new char[] { getDecimalSeparator() });
        ((AppCompatButton)dialogView.findViewById(R.id.dialog_calculator_separator)).setText(d);
        dialogView.findViewById(R.id.dialog_calculator_separator).setEnabled(mCurrency != null && mCurrency.getDigits() > 0);
        dialogView.findViewById(R.id.dialog_calculator_separator).setOnClickListener(v -> {
            if (!mText.contains(String.valueOf(getDecimalSeparator())) || mFirstInput) {
                if (mFirstInput) {
                    mText = "";
                    mCurrentNumber = "";
                    mFirstInput = false;
                    if (mCalculatorString.length() > 0) {
                        mCurrentIsNegative = false;
                    }
                }
                if (mText.length() > 0) {
                    setCurrentNumber(mCurrentNumber + getDecimalSeparator());
                } else {
                    mText = "0";
                    setCurrentNumber("0" + getDecimalSeparator());
                }
                mText += getDecimalSeparator();
            }
        });
        dialogView.findViewById(R.id.dialog_calculator_change_sign).setOnClickListener(v -> {
            mFirstInput = false;
            mCurrentIsNegative = !mCurrentIsNegative;
            setCurrentNumber(mCurrentNumber);
        });
        dialogView.findViewById(R.id.dialog_calculator_clear).setOnClickListener(v -> {
            mFirstInput = false;
            mText = "";
            mCurrentIsNegative = false;
            setCurrentNumber("0");
            //CalculatorString = string.Empty;
            mPrevNumber = null;
        });
        dialogView.findViewById(R.id.dialog_calculator_backspace).setOnClickListener(v -> {
            mFirstInput = false;
        });

        View.OnClickListener operationButtonListner = v -> {
            if (mPrevNumber != null && mCurrentOperation != null && mCurrentOperation != "") {
                //setHistoryText(getHistoryText() + );
            }
        };
        dialogView.findViewById(R.id.dialog_calculator_add).setOnClickListener(operationButtonListner);
        dialogView.findViewById(R.id.dialog_calculator_substract).setOnClickListener(operationButtonListner);
        dialogView.findViewById(R.id.dialog_calculator_multiply).setOnClickListener(operationButtonListner);
        dialogView.findViewById(R.id.dialog_calculator_devide).setOnClickListener(operationButtonListner);
    }

    private void setCurrentNumber(String value) {
        mCurrentNumber = value;
        mAmountTextView.setText(getCurrentNumber());
    }

    private String getCurrentNumber() {
        double number = 0;
        try {
            number = Math.abs(NumberFormat.getInstance(Locale.getDefault()).parse(mCurrentNumber).doubleValue());
        } catch (ParseException e) {
            e.printStackTrace();
        }
        if (mCurrentIsNegative)
            number = -number;
        return DecimalFormat.getInstance(Locale.getDefault()).format(number);
    }

    private void setHistoryText() {
        mHistoryTextView.setText(mCalculatorHistory);
    }

    private String getHistoryText() {
        return mHistoryTextView.getText().toString();
    }

}
