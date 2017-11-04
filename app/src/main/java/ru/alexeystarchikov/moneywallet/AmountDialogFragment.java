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
    private AmountDialogListener mAmountDialogListener;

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
        mCurrency = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getCurrencyDao()
                .get((savedInstanceState != null ? savedInstanceState : getArguments()).getInt(ARG_CURRENCY_ID));
        mAmountTextView = view.findViewById(R.id.dialog_calculator_amount);
        mAmountTextView.setText(mCurrency.amountToText((BigDecimal)(savedInstanceState != null ? savedInstanceState : getArguments()).getSerializable(ARG_AMOUNT)));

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

}
