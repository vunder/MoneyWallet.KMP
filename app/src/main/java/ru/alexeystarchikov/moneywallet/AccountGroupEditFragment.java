package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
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

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = super.onCreateView(inflater, container, savedInstanceState);

        setHasOptionsMenu(true);
        if (getActivity() != null) {
            ActionBar actionbar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionbar != null) {
                actionbar.setDisplayHomeAsUpEnabled(true);
            }
        }

        return view;
    }
}
