package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.DialogFragment;
import android.support.v7.app.AlertDialog;
import android.support.v7.widget.AppCompatCheckBox;
import android.support.v7.widget.AppCompatTextView;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.support.v7.widget.SearchView;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import javax.inject.Inject;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.internal.subscriptions.SubscriptionHelper;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxSearchView;

import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class BudgetReceiverSelectionDialogFragment extends DialogFragment {

    private static final String ARG_RECEIVERS = BudgetReceiverSelectionDialogFragment.class.getName() + ".RECEIVERS";

    public static BudgetReceiverSelectionDialogFragment newInstance(List<Receiver> receivers) {
        BudgetReceiverSelectionDialogFragment fragment = new BudgetReceiverSelectionDialogFragment();
        Bundle args = new Bundle();
        if (receivers != null && !receivers.isEmpty()) {
            String ids[] = new String[receivers.size()];
            for (int i = 0; i < receivers.size(); ++i) {
                ids[i] = receivers.get(i) != null ? Integer.toString(receivers.get(i).getId()) : "null";
            }
            args.putString(ARG_RECEIVERS, TextUtils.join(",", ids));
        }
        fragment.setArguments(args);
        return fragment;
    }

    public BudgetReceiverSelectionDialogFragment() {
    }

    private BudgetReceiverSelectionDialogListener mSelectionDialogListener;
    private ReceiverAdapter mAdapter;
    private List<Receiver> mReceivers;
    @Inject
    MoneyWalletDatabase mDatabase;

    public interface BudgetReceiverSelectionDialogListener {
        void onSelected(List<Receiver> receivers);
    }

    public void setOnBudgetReceiverSelectionDialogListener(BudgetReceiverSelectionDialogListener listener) {
        mSelectionDialogListener = listener;
    }

    private void raiseSelection(List<Receiver> receivers) {
        if (mSelectionDialogListener != null) {
            mSelectionDialogListener.onSelected(receivers);
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_receiver_selection, null);
        setupDialog(view, savedInstanceState != null ? savedInstanceState : getArguments());

        return new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .setPositiveButton(R.string.dialog_ok, (dialogInterface, i) -> {
                    List<Receiver> receivers = new ArrayList<>();
                    if (mAdapter.getSelected().contains(null)) {
                        receivers.add(null);
                    }
                    for (Receiver receiver : mReceivers) {
                        if (mAdapter.getSelected().contains(receiver.getId())) {
                            receivers.add(receiver);
                        }
                    }
                    raiseSelection(receivers);
                    dialogInterface.dismiss();
                })
                .setNegativeButton(R.string.dialog_cancel, (dialogInterface, i) -> dialogInterface.cancel())
                .create();
    }

    private Disposable mSubscription;

    private void setupDialog(View dialogView, Bundle bundle) {
        RecyclerView recyclerView = dialogView.findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        List<Integer> ids = new ArrayList<>();
        if (bundle.containsKey(ARG_RECEIVERS)) {
            String[] stringIds = bundle.getString(ARG_RECEIVERS, "").split(Pattern.quote(","));
            for (String stringId : stringIds) {
                ids.add(stringId.equals("null") ? null : Integer.parseInt(stringId));
            }
        }
        mAdapter = new ReceiverAdapter(ids);
        recyclerView.setAdapter(mAdapter);
        if (getContext() != null) {
            mDatabase
                    .getReceiverDao()
                    .getAll()
                    .observe(this, receivers -> {
                        if (ids.isEmpty() && receivers != null) {
                            ids.add(null);
                            for (Receiver receiver : receivers) {
                                ids.add(receiver.getId());
                            }
                        }
                        mReceivers = receivers;
                        mAdapter.setItems(mReceivers);
                    });
        }

        SearchView searchView = dialogView.findViewById(R.id.search_view);
        mSubscription = RxSearchView.queryTextChangeEvents(searchView)
                .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(this::queryReceivers);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mSubscription.dispose();
    }

    private void queryReceivers(String searchText) {
        if (getContext() != null) {
            mDatabase
                    .getReceiverDao()
                    .getAll(searchText)
                    .observe(this, receivers -> mAdapter.setItems(receivers));
        }
    }

    private interface ReceiverListener {
        void onCheckReceiver(Receiver receiver);
        void onUncheckReceiver(Receiver receiver);
    }

    private class ReceiverHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private Receiver mReceiver;
        private boolean mSelected;
        private TextView mNameTextView;
        private CheckBox mCheckBox;
        private ReceiverListener mListener;

        private ReceiverHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_selectable_receiver, parent, false));

            mNameTextView = itemView.findViewById(R.id.receiver_name);
            mCheckBox = itemView.findViewById(R.id.receiver_selector);
        }

        public void bind(Receiver receiver, boolean selected, ReceiverListener listener) {
            mReceiver = receiver;
            mSelected = selected;
            mListener = listener;
            mNameTextView.setText(receiver != null ? receiver.getName() : getString(R.string.budget_receivers_empty));
            mNameTextView.setOnClickListener(this);
            mCheckBox.setChecked(selected);
            mCheckBox.setOnClickListener(this);
            itemView.setOnClickListener(v -> {
                if (mSelected) {
                    mListener.onCheckReceiver(mReceiver);
                } else {
                    mListener.onUncheckReceiver(mReceiver);
                }
            });
        }

        void unbind() {
            itemView.setOnClickListener(null);
            mNameTextView.setOnClickListener(null);
            mCheckBox.setOnClickListener(null);
        }

        @Override
        public void onClick(View view) {
            if (view.getClass() == AppCompatTextView.class) {
                mSelected = !mSelected;
                mCheckBox.setChecked(mSelected);
                itemView.performClick();
            } else if (view.getClass() == AppCompatCheckBox.class) {
                mSelected = mCheckBox.isChecked();
                itemView.performClick();
            }
        }
    }

    private class ReceiverAdapter extends RecyclerView.Adapter<ReceiverHolder> {

        private final List<Receiver> mReceivers = new ArrayList<>();
        private final List<Integer> mSelected;

        ReceiverAdapter(List<Integer> selectedIds) {
            mSelected = selectedIds;
        }

        @Override
        public int getItemCount() {
            return mReceivers.size();
        }

        @Override
        public void onBindViewHolder(@NonNull ReceiverHolder holder, int position) {
            Receiver receiver = mReceivers.get(position);
            holder.bind(
                    receiver,
                    mSelected.contains(receiver != null ? receiver.getId() : null),
                    new ReceiverListener() {
                        @Override
                        public void onCheckReceiver(Receiver receiver) {
                            Integer value = receiver != null ? receiver.getId() : null;
                            if (!mSelected.contains(value))
                                mSelected.add(value);
                        }

                        @Override
                        public void onUncheckReceiver(Receiver receiver) {
                            Integer value = receiver != null ? receiver.getId() : null;
                            if (mSelected.contains(value))
                                mSelected.remove(value);
                        }
                    }
            );
        }

        @Override
        public void onViewRecycled(@NonNull ReceiverHolder holder) {
            holder.itemView.setOnClickListener(null);
            holder.unbind();
            super.onViewRecycled(holder);
        }

        @NonNull
        @Override
        public ReceiverHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ReceiverHolder(layoutInflater, parent);
        }

        void setItems(List<Receiver> receivers) {
            mReceivers.clear();
            mReceivers.add(null);
            mReceivers.addAll(receivers);
            notifyDataSetChanged();
        }

        List<Integer> getSelected() {
            return mSelected;
        }
    }

}
