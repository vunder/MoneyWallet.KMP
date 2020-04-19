package ru.alexeystarchikov.moneywallet.Dialogs;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;

import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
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

        mViewModel = new ViewModelProvider(this, mViewModelFactory).get(AmountViewModel.class);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mDisposable.dispose();
    }

    private Unbinder mUnbinder;

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        @SuppressLint("InflateParams") View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_calculator, null, false);
        if (savedInstanceState != null) {
            mInitialized = savedInstanceState.getBoolean("init", false);
        }
        mUnbinder = ButterKnife.bind(this, view);
        setupDialog(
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
                .setOnKeyListener((di, keyCode, event) -> {
                    if (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
                        mViewModel.inputNumber(Integer.toString(keyCode - KeyEvent.KEYCODE_0));
                        return true;
                    } else if (keyCode >= KeyEvent.KEYCODE_NUMPAD_0 && keyCode <= KeyEvent.KEYCODE_NUMPAD_9) {
                        mViewModel.inputNumber(Integer.toString(keyCode - KeyEvent.KEYCODE_NUMPAD_9));
                        return true;
                    } else if (keyCode == KeyEvent.KEYCODE_EQUALS || keyCode == KeyEvent.KEYCODE_NUMPAD_EQUALS) {
                        mViewModel.equals();
                        return true;
                    } else if (keyCode == KeyEvent.KEYCODE_PLUS) {
                        mViewModel.plus();
                        return true;
                    } else if (keyCode == KeyEvent.KEYCODE_MINUS) {
                        mViewModel.minus();
                        return true;
                    } else if (keyCode == KeyEvent.KEYCODE_NUMPAD_MULTIPLY) {
                        mViewModel.multiply();
                        return true;
                    } else if (keyCode == KeyEvent.KEYCODE_NUMPAD_DIVIDE) {
                        mViewModel.divide();
                        return true;
                    } else if (keyCode == KeyEvent.KEYCODE_NUMPAD_DOT || keyCode == KeyEvent.KEYCODE_NUMPAD_COMMA || keyCode == KeyEvent.KEYCODE_COMMA) {
                        mViewModel.separator();
                        return true;
                    } else if (keyCode == KeyEvent.KEYCODE_DEL) {
                        mViewModel.back();
                        return true;
                    } else if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
                        di.dismiss();
                        return true;
                    } else if (keyCode == KeyEvent.KEYCODE_ENTER) {
                        mViewModel.equals();
                        if (mAmountDialogListener != null) {
                            mAmountDialogListener.onAmountInput(mViewModel.getCurrentNumber());
                        }
                        di.dismiss();
                        return true;
                    }
                    return false;
                })
                .setView(view)
                .create();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putInt(ARG_CURRENCY_ID, mCurrency.getId());
        outState.putBoolean(ARG_IS_NEGATIVE, mIsNegative);
        outState.putInt(ARG_SIGN_USAGE, mSignUsage.ordinal());
        outState.putBoolean("init", mInitialized);
    }

    @Override
    public void onDestroyView() {
        mUnbinder.unbind();
        super.onDestroyView();
    }

    private char getDecimalSeparator() {
        return DecimalFormatSymbols.getInstance(Locale.getDefault()).getDecimalSeparator();
    }

    @BindView(R.id.dialog_calculator_amount)
    TextView mAmountTextView;
    @BindView(R.id.dialog_calculator_history)
    TextView mHistoryTextView;
    @BindView(R.id.dialog_calculator_separator)
    Button mSeparatorButton;

    @OnClick({R.id.dialog_calculator_digit0, R.id.dialog_calculator_digit1,
            R.id.dialog_calculator_digit2, R.id.dialog_calculator_digit3,
            R.id.dialog_calculator_digit4, R.id.dialog_calculator_digit5,
            R.id.dialog_calculator_digit6, R.id.dialog_calculator_digit7,
            R.id.dialog_calculator_digit8, R.id.dialog_calculator_digit9})
    void digitClick(Button buttonView) {
        mViewModel.inputNumber(buttonView.getTag().toString());
    }

    @OnClick(R.id.dialog_calculator_separator)
    void separator() {
        mViewModel.separator();
    }

    @OnClick(R.id.dialog_calculator_change_sign)
    void changeSign() {
        mViewModel.sign();
    }

    @OnClick(R.id.dialog_calculator_clear)
    void clear() {
        mViewModel.reset();
    }

    @OnClick(R.id.dialog_calculator_backspace)
    void backspace() {
        mViewModel.back();
    }

    @OnClick(R.id.dialog_calculator_equals)
    void equals() {
        mViewModel.equals();
    }

    @OnClick(R.id.dialog_calculator_add)
    void add() {
        mViewModel.plus();
    }

    @OnClick(R.id.dialog_calculator_substract)
    void subtract() {
        mViewModel.minus();
    }

    @OnClick(R.id.dialog_calculator_multiply)
    void multiply() {
        mViewModel.multiply();
    }

    @OnClick(R.id.dialog_calculator_devide)
    void divide() {
        mViewModel.divide();
    }

    private void setupDialog(Bundle bundle) {
        mCurrency = mDatabase
                .getCurrencyDao()
                .get(bundle.getInt(ARG_CURRENCY_ID));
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

        String d = new String(new char[]{getDecimalSeparator()});
        mSeparatorButton.setText(d);
        mSeparatorButton.setEnabled(mCurrency != null && mCurrency.getDigits() > 0);

        //dialogView.findViewById(R.id.dialog_calculator_change_sign).setEnabled();

        mViewModel.currentNumber().removeObservers(this);
        mViewModel.currentNumber().observe(this, mAmountTextView::setText);
        mViewModel.history().removeObservers(this);
        mViewModel.history().observe(this, mHistoryTextView::setText);

        if (!mInitialized) {
            mViewModel.setup(amount, mCurrency, mIsNegative, mSignUsage);
            mInitialized = true;
        }
    }
}
