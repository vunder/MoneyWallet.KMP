package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.textfield.TextInputEditText;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.R;

public class LinkEditFragment extends Fragment {
    public static LinkEditFragment newInstance() {
        LinkEditFragment fragment = new LinkEditFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @BindView(R.id.short_title)
    TextInputEditText shortTitleEditText;
    @BindView(R.id.long_title)
    TextInputEditText longTitleEditText;
    @BindView(R.id.transaction_edit_use_location)
    Switch locationSwitch;
    @BindView(R.id.transaction_edit_memo)
    TextInputEditText memoEditText;

    private Unbinder unbinder;
    private Transaction transaction;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_link_edit, container, false);
        unbinder = ButterKnife.bind(this, view);
        locationSwitch.setVisibility(View.GONE);
        if (getActivity() != null) {
            Bundle bundle = getActivity().getIntent().getExtras();
            if (bundle != null) {
                shortTitleEditText.setText(bundle.getString(LinksHelper.SHORT_TITLE));
                longTitleEditText.setText(bundle.getString(LinksHelper.LONG_TITLE));
                transaction = LinksHelper.bundleToTransaction(bundle);
                memoEditText.setText(transaction.getMemo());
            }
        }
        return view;
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }
}
