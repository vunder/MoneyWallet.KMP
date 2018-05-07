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
import android.view.ViewGroup;
import android.widget.TextView;

import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

import javax.inject.Inject;

import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.NegativeSignUsage;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.ViewModels.AmountViewModel;

public class AmountDialogFragment extends DialogFragment {

    private static final String ARG_AMOUNT = AmountDialogFragment.class.getName() + ".AMOUNT";
    private static final String ARG_CURRENCY_ID = AmountDialogFragment.class.getName() + ".CURRENCY_ID";
    private static final String ARG_IS_NEGATIVE = AmountDialogFragment.class.getName() + ".IS_NEGATIVE";
    private static final String ARG_SIGN_USAGE = AmountDialogFragment.class.getName() + ".SIGN_USAGE";

    private Currency mCurrency;
    private AmountDialogListener mAmountDialogListener;
    private boolean mIsNegative;
    private NegativeSignUsage mSignUsage;
    private boolean mInitialized = false;
    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private AmountViewModel mViewModel;
    private CompositeDisposable mDisposable = new CompositeDisposable();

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
                                                   boolean isNegative) {
        return newInstance(amount, currency, isNegative, NegativeSignUsage.DontCare);
    }

        public static AmountDialogFragment newInstance(@NotNull BigDecimal amount,
                                                   @NotNull Currency currency,
                                                   boolean isNegative,
                                                   NegativeSignUsage usage) {
        AmountDialogFragment fragment = new AmountDialogFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_AMOUNT, amount);
        args.putInt(ARG_CURRENCY_ID, currency.getId());
        args.putBoolean(ARG_IS_NEGATIVE, isNegative);
        args.putInt(ARG_SIGN_USAGE, usage.ordinal());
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

    @Override
    public void onDestroy() {
        super.onDestroy();
        mDisposable.dispose();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        @SuppressLint("InflateParams") View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_calculator, null, false);
        if (savedInstanceState != null) {
            mInitialized = savedInstanceState.getBoolean("init", false);
        }
        setupDialog(
                view,
                savedInstanceState != null ?
                        savedInstanceState :
                        (getArguments() != null ? getArguments() : new Bundle())
        );

        return new AlertDialog.Builder(getContext())
                .setPositiveButton(R.string.dialog_ok, (dialogInterface, which) -> {
                    mViewModel.equals();
                    if (mAmountDialogListener != null) {
                        mAmountDialogListener.onAmountInput(mViewModel.getCurrentNumber());
                    }
                    dialogInterface.dismiss();
                })
                .setNegativeButton(R.string.dialog_cancel, (dialogInterface, which) -> dialogInterface.dismiss())
                .setView(view)
                .create();
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putInt(ARG_CURRENCY_ID, mCurrency.getId());
        outState.putBoolean(ARG_IS_NEGATIVE, mIsNegative);
        outState.putInt(ARG_SIGN_USAGE, mSignUsage.ordinal());
        outState.putBoolean("init", mInitialized);
//        try {
//            outState.putSerializable(ARG_AMOUNT, BigDecimal.valueOf(NumberFormat.getInstance(Locale.getDefault()).parse(getCurrentNumber()).doubleValue()));
//        } catch (ParseException e) {
//            e.printStackTrace();
//        }
    }

    @Override
    public void onStart() {
        super.onStart();

//        Dialog dialog = getDialog();
//        if (dialog != null && dialog.getWindow() != null)
//        {
//            int width = ViewGroup.LayoutParams.MATCH_PARENT;
//            int height = ViewGroup.LayoutParams.MATCH_PARENT;
//            dialog.getWindow().setLayout(width, height);
//        }
    }

    private char getDecimalSeparator() {
        return DecimalFormatSymbols.getInstance(Locale.getDefault()).getDecimalSeparator();
    }

    private void setupDialog(View dialogView, Bundle bundle) {
        mCurrency = mDatabase
                .getCurrencyDao()
                .get(bundle.getInt(ARG_CURRENCY_ID));
        TextView amountTextView = dialogView.findViewById(R.id.dialog_calculator_amount);
        TextView historyTextView = dialogView.findViewById(R.id.dialog_calculator_history);
        BigDecimal amount = (BigDecimal) bundle.getSerializable(ARG_AMOUNT);
        if (amount == null)
            amount = BigDecimal.ZERO;
        mSignUsage = NegativeSignUsage.values()[bundle.getInt(ARG_SIGN_USAGE, 0)];
        mIsNegative = bundle.getBoolean(ARG_IS_NEGATIVE, amount.compareTo(BigDecimal.ZERO) < 0);
        if (mIsNegative) {
            amount = amount.abs().negate();
        } else {
            amount = amount.abs();
        }

        View.OnClickListener digitButtonListner = buttonView -> mViewModel.inputNumber(buttonView.getTag().toString());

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
        dialogView.findViewById(R.id.dialog_calculator_separator).setOnClickListener(v -> mViewModel.separator());
        //dialogView.findViewById(R.id.dialog_calculator_change_sign).setEnabled();
        dialogView.findViewById(R.id.dialog_calculator_change_sign).setOnClickListener(v -> mViewModel.sign());
        dialogView.findViewById(R.id.dialog_calculator_clear).setOnClickListener(v -> mViewModel.clear());
        dialogView.findViewById(R.id.dialog_calculator_backspace).setOnClickListener(v -> mViewModel.back());
        dialogView.findViewById(R.id.dialog_calculator_equals).setOnClickListener(v -> mViewModel.equals());

        dialogView.findViewById(R.id.dialog_calculator_add).setOnClickListener(v -> mViewModel.plus());
        dialogView.findViewById(R.id.dialog_calculator_substract).setOnClickListener(v -> mViewModel.minus());
        dialogView.findViewById(R.id.dialog_calculator_multiply).setOnClickListener(v -> mViewModel.multiply());
        dialogView.findViewById(R.id.dialog_calculator_devide).setOnClickListener(v -> mViewModel.devide());

        mViewModel.currentNumber().observe(this, amountTextView::setText);
        mViewModel.history().observe(this, historyTextView::setText);
        if (!mInitialized) {
            mViewModel.setup(amount, mCurrency, mIsNegative, mSignUsage);
            mInitialized = true;
        }
    }

}
