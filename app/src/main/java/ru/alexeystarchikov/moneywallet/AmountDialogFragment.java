package ru.alexeystarchikov.moneywallet;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.v4.app.DialogFragment;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.text.DecimalFormatSymbols;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;

/**
 * Created by alexe on 04.11.2017.
 */

public class AmountDialogFragment extends DialogFragment {

    private static final String ARG_AMOUNT = AmountDialogFragment.class.getName() + ".AMOUNT";
    private static final String ARG_CURRENCY_ID = AmountDialogFragment.class.getName() + ".CURRENCY_ID";

    private Currency mCurrency;
    private TextView mAmountTextView;
    private TextView mHistoryTextView;
    private AmountDialogListener mAmountDialogListener;
    private boolean mFirstInput;
    private String mText;
    private String mCurrentNumber;
    private String mCalculatorString;
    private boolean mCurrentIsNegative;

    public interface AmountDialogListener {
        void onAmountInput(BigDecimal amount);
    }

    public void setAmountDialogListener(AmountDialogListener listener) {
        mAmountDialogListener = listener;
    }

    public AmountDialogFragment() {}

    public static AmountDialogFragment newInstance(@NotNull BigDecimal amount,
                                                   @NotNull Currency currency) {
        AmountDialogFragment fragment = new AmountDialogFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_AMOUNT, amount);
        args.putInt(ARG_CURRENCY_ID, currency.getId());
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_calculator, null);
        setupDialog(view, savedInstanceState);

        return new AlertDialog.Builder(getActivity())
                .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        if (mAmountDialogListener != null) {
                            mAmountDialogListener.onAmountInput(BigDecimal.TEN);
                        }
                        dialogInterface.dismiss();
                    }
                })
                .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        dialogInterface.dismiss();
                    }
                })
                .setView(view)
                .create();
    }

    private char getDecimalSeparator() {
        return DecimalFormatSymbols.getInstance().getDecimalSeparator();
    }

    private void setupDialog(View view, Bundle savedInstanceState) {
        mCurrency = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getCurrencyDao()
                .get((savedInstanceState != null ? savedInstanceState : getArguments()).getInt(ARG_CURRENCY_ID));
        mAmountTextView = view.findViewById(R.id.dialog_calculator_amount);
        mHistoryTextView = view.findViewById(R.id.dialog_calculator_history);
        BigDecimal amount = (BigDecimal)(savedInstanceState != null ? savedInstanceState : getArguments())
                .getSerializable(ARG_AMOUNT);
        mCalculatorString = "";
        mCurrentIsNegative = (amount.compareTo(BigDecimal.ZERO) < 0);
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
                    setCurrentNumber(amountText);
                }
                mText = mCurrentNumber.replace(String.valueOf(DecimalFormatSymbols.getInstance().getGroupingSeparator()), "");
            } else {
                setCurrentNumber("0");
                mText = "";
            }
        }
        mFirstInput = true;

        View.OnClickListener digitButtonListner = new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                int digit = Integer.parseInt(view.getTag().toString());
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
            }
        };

        view.findViewById(R.id.dialog_calculator_digit0).setOnClickListener(digitButtonListner);
        view.findViewById(R.id.dialog_calculator_digit1).setOnClickListener(digitButtonListner);
        view.findViewById(R.id.dialog_calculator_digit2).setOnClickListener(digitButtonListner);
        view.findViewById(R.id.dialog_calculator_digit3).setOnClickListener(digitButtonListner);
        view.findViewById(R.id.dialog_calculator_digit4).setOnClickListener(digitButtonListner);
        view.findViewById(R.id.dialog_calculator_digit5).setOnClickListener(digitButtonListner);
        view.findViewById(R.id.dialog_calculator_digit6).setOnClickListener(digitButtonListner);
        view.findViewById(R.id.dialog_calculator_digit7).setOnClickListener(digitButtonListner);
        view.findViewById(R.id.dialog_calculator_digit8).setOnClickListener(digitButtonListner);
        view.findViewById(R.id.dialog_calculator_digit9).setOnClickListener(digitButtonListner);
        //view.findViewById(R.id.dialog_calculator_separator).setText(getDecimalSeparator());
        String n = view.findViewById(R.id.dialog_calculator_separator).getClass().getSimpleName();
        view.findViewById(R.id.dialog_calculator_separator).setEnabled(mCurrency != null && mCurrency.getDigits() > 0);
        view.findViewById(R.id.dialog_calculator_separator).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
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
            }
        });
        view.findViewById(R.id.dialog_calculator_change_sign).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mFirstInput = false;
                mCurrentIsNegative = !mCurrentIsNegative;
                setCurrentNumber(mCurrentNumber);
            }
        });
        view.findViewById(R.id.dialog_calculator_clear).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mFirstInput = false;
                mText = "";
                mCurrentIsNegative = false;
                setCurrentNumber("0");
                //CalculatorString = string.Empty;
                //_prevNumber = null;
            }
        });
        view.findViewById(R.id.dialog_calculator_backspace).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mFirstInput = false;
            }
        });

    }

    private void setCurrentNumber(String value) {
        mCurrentNumber = value;
        mAmountTextView.setText(/*getCurrentNumber()*/mCurrentNumber);
    }

    private String getCurrentNumber() {
        return "";
    }

}
