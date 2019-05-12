package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

public class AccountGroupEditFragment extends Fragment {

    private static final String ARG_ACCOUNT_GROUP_ID = "ACCOUNT_GROUP_ID";

    public static AccountGroupEditFragment newInstance(int accountGroupId) {
        AccountGroupEditFragment fragment = new AccountGroupEditFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_ACCOUNT_GROUP_ID, accountGroupId);
        fragment.setArguments(args);
        return fragment;
    }

}
