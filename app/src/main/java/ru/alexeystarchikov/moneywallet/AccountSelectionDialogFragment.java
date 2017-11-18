package ru.alexeystarchikov.moneywallet;

import android.app.Dialog;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.DialogFragment;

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
        AccountSelectionDialogFragment fragment = new AccountSelectionDialogFragment();
        Bundle args = new Bundle();
        if (account != null) {
            args.putInt(ARG_ACCOUNT_ID, account.getId());
        }
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        return super.onCreateDialog(savedInstanceState);
    }
}
