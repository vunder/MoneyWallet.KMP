package ru.alexeystarchikov.moneywallet;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.DialogFragment;
import android.view.LayoutInflater;
import android.view.View;

import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;

import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;

/**
 * Created by alexe on 18.11.2017.
 */

public class AccountSelectionDialogFragment extends DialogFragment {

    private static final String ARG_ACCOUNT_ID = AccountSelectionDialogFragment.class.getName() + ".ACCOUNT_ID";

    private Account mSelectedAccount;
    private AccountSelectionDialogListener mAccountSelectionDialogListener;

    public interface AccountSelectionDialogListener {
        void onAccountSelected(Account account);
    }

    public void setAccountSelectionDialogListener(AccountSelectionDialogFragment.AccountSelectionDialogListener listener) {
        mAccountSelectionDialogListener = listener;
    }

    public AccountSelectionDialogFragment() {
    }

    public static AccountSelectionDialogFragment newInstance(@Nullable Account account) {
        return newInstance(account != null ? account.getId() : 0);
    }

    public static AccountSelectionDialogFragment newInstance() {
        return newInstance(0);
    }

    public static AccountSelectionDialogFragment newInstance(int accountId) {
        AccountSelectionDialogFragment fragment = new AccountSelectionDialogFragment();
        Bundle args = new Bundle();
        if (accountId > 0) {
            args.putInt(ARG_ACCOUNT_ID, accountId);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_account_selection, null);
//        setupDialog(view, savedInstanceState != null ? savedInstanceState : getArguments());

        return new AlertDialog.Builder(getActivity())
                .setCancelable(true)
                .setNegativeButton(R.string.dialog_cancel, (dialogInterface, which) -> {
                    dialogInterface.dismiss();
                })
                .setView(view)
                .create();
    }

}
