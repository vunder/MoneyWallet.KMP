package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.databinding.FragmentLinkEditBinding;

public class LinkEditFragment extends Fragment {
    public static LinkEditFragment newInstance() {
        LinkEditFragment fragment = new LinkEditFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    private Transaction transaction;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        FragmentLinkEditBinding binding = FragmentLinkEditBinding.inflate(inflater, container, false);
        binding.confirmation.transactionEditUseLocation.setVisibility(View.GONE);
        if (savedInstanceState == null && getActivity() != null && getActivity().getIntent().getExtras() != null) {
            Bundle bundle = getActivity().getIntent().getExtras();
            transaction = LinksHelper.bundleToTransaction(bundle);
            binding.shortTitle.setText(bundle.getString(LinksHelper.SHORT_TITLE));
            binding.longTitle.setText(bundle.getString(LinksHelper.LONG_TITLE));
            binding.memo.transactionEditMemo.setText(transaction.getMemo());
        }
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }
}
