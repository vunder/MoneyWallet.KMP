package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import java.math.BigDecimal;

import javax.inject.Inject;

import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.R;

public class CurrencyTransferDialogFragment extends DialogFragment {

    private final static String ARG_AMOUNT = CurrencyTransferDialogFragment.class.getSimpleName() + ".AMOUNT";
    private final static String ARG_SOURCE_CURRENCY = CurrencyTransferDialogFragment.class.getSimpleName() + ".SOURCE_CURRENCY";
    private final static String ARG_DEST_CURRENCY = CurrencyTransferDialogFragment.class.getSimpleName() + ".DEST_CURRENCY";
    private final static String ARG_DEST_AMOUNT = CurrencyTransferDialogFragment.class.getSimpleName() + ".DEST_AMOUNT";

    static Maybe<BigDecimal> transfer(FragmentManager fragmentManager, BigDecimal amount,
                                      int sourceCurrencyId, int destCurrencyId) {
        return Maybe.create(source -> {
            CurrencyTransferDialogFragment fragment = new CurrencyTransferDialogFragment();
            Bundle args = new Bundle();
            args.putSerializable(ARG_AMOUNT, amount);
            args.putInt(ARG_SOURCE_CURRENCY, sourceCurrencyId);
            args.putInt(ARG_DEST_CURRENCY, destCurrencyId);
            fragment.setArguments(args);
            fragment.show(fragmentManager, "CurrencyTransferDialogFragment");
            fragment.setOnCurrencyTransferDialogListener(result -> {
                if (result != null) {
                    source.onSuccess(result);
                } else {
                    source.onComplete();
                }
            });
        });
    }

    private interface OnCurrencyTransferDialogListener {
        void onCurrencyTransferDialogListener(BigDecimal amount);
    }

    private OnCurrencyTransferDialogListener mListener;

    private void setOnCurrencyTransferDialogListener(OnCurrencyTransferDialogListener listener) {
        mListener = listener;
    }

    private void raiseAmount(BigDecimal amount) {
        if (mListener != null) {
            mListener.onCurrencyTransferDialogListener(amount);
        }
    }

    @Inject
    MoneyWalletDatabase mDatabase;
    private Unbinder mUnbinder;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();
    private BigDecimal mSourceAmount;
    private BigDecimal mDestAmount;
    private Currency mSourceCurrency;
    private Currency mDestCurrency;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        int sourceId = 0;
        int destId = 0;
        if (savedInstanceState != null) {
            mSourceAmount = (BigDecimal) savedInstanceState.getSerializable(ARG_AMOUNT);
            mDestAmount = (BigDecimal) savedInstanceState.getSerializable(ARG_DEST_AMOUNT);
            sourceId = savedInstanceState.getInt(ARG_SOURCE_CURRENCY);
            destId = savedInstanceState.getInt(ARG_DEST_CURRENCY);
        } else if (getArguments() != null) {
            Bundle arguments = getArguments();
            mSourceAmount = (BigDecimal) arguments.getSerializable(ARG_AMOUNT);
            mDestAmount = BigDecimal.ZERO;
            sourceId = arguments.getInt(ARG_SOURCE_CURRENCY);
            destId = arguments.getInt(ARG_DEST_CURRENCY);
        } else {
            raiseAmount(null);
        }
        mSourceCurrency = mDatabase.getCurrencyDao().get(sourceId);
        mDestCurrency = mDatabase.getCurrencyDao().get(destId);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putSerializable(ARG_AMOUNT, mSourceAmount);
        outState.putSerializable(ARG_SOURCE_CURRENCY, mSourceCurrency.getId());
        outState.putSerializable(ARG_DEST_CURRENCY, mDestCurrency.getId());
        outState.putSerializable(ARG_DEST_AMOUNT, mDestAmount);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_currency_transfer, null, false);
        mUnbinder = ButterKnife.bind(this, view);

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setTitle(R.string.currency_transfer)
                .setView(view)
                .setPositiveButton(R.string.dialog_ok, (di, w) -> raiseAmount(mDestAmount))
                .setNegativeButton(R.string.dialog_cancel, (di, w) -> raiseAmount(null))
                .setCancelable(true)
                .create();
        dialog.setCanceledOnTouchOutside(false);

        return dialog;
    }

    @Override
    public void onDestroyView() {
        mUnbinder.unbind();

        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }
}
