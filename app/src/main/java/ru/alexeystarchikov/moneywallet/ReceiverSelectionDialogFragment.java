package ru.alexeystarchikov.moneywallet;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.DialogFragment;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.support.v7.widget.SearchView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Receiver;

/**
 * Created by alexe on 18.11.2017.
 */

public class ReceiverSelectionDialogFragment extends DialogFragment {

    private static final String ARG_RECEIVER_ID = ReceiverSelectionDialogFragment.class.getName() + ".RECEIVER_ID";

    private ReceiverSelectionDialogFragment.ReceiverSelectionDialogListener mReceiverSelectionDialogListener;
    private RecyclerView mReceiverRecyclerView;
    private SearchView mSearchView;
    private ReceiverSelectionDialogFragment.ReceiverAdapter mAdapter;

    public interface ReceiverSelectionDialogListener {
        void onReceiverSelected(Receiver receiver);
    }

    public void setOnReceiverSelectionDialogListener(ReceiverSelectionDialogFragment.ReceiverSelectionDialogListener listener) {
        mReceiverSelectionDialogListener = listener;
    }

    public ReceiverSelectionDialogFragment() {
    }

    public static ReceiverSelectionDialogFragment newInstance(@Nullable Receiver receiver) {
        return newInstance(receiver.getId());
    }

    public static ReceiverSelectionDialogFragment newInstance(Integer receiverId) {
        ReceiverSelectionDialogFragment fragment = new ReceiverSelectionDialogFragment();
        Bundle args = new Bundle();
        if (receiverId != null && receiverId > 0) {
            args.putInt(ARG_RECEIVER_ID, receiverId);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_receiver_selection, null);
        setupDialog(view, savedInstanceState != null ? savedInstanceState : getArguments());

        return new AlertDialog.Builder(getActivity())
                .setCancelable(true)
                .setView(view)
                .create();
    }

    private void setupDialog(View dialogView, Bundle bundle) {
        mReceiverRecyclerView = dialogView.findViewById(R.id.recycler_view);
        mReceiverRecyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        mAdapter = new ReceiverSelectionDialogFragment.ReceiverAdapter();
        mReceiverRecyclerView.setAdapter(mAdapter);
        MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getReceiverDao()
                .getAll()
                .observe(getActivity(), list -> {
                    mAdapter.setItems(list);
                    if (getArguments().containsKey(ARG_RECEIVER_ID)) {
                        int id = getArguments().getInt(ARG_RECEIVER_ID);
                        for (int i = 0; i < list.size(); ++i) {
                            if (list.get(i).getId() == id) {
                                mReceiverRecyclerView.scrollToPosition(i);
                                break;
                            }
                        }
                    }
                });
        mSearchView = dialogView.findViewById(R.id.search_view);
        mSearchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                queryReceivers(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                queryReceivers(newText);
                return true;
            }

            private void queryReceivers(String searchText) {
                MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getReceiverDao()
                        .getAll("%" + searchText + "%")
                        .observe(getActivity(), list -> {
                            mAdapter.setItems(list);
                            if (getArguments().containsKey(ARG_RECEIVER_ID)) {
                                int id = getArguments().getInt(ARG_RECEIVER_ID);
                                for (int i = 0; i < list.size(); ++i) {
                                    if (list.get(i).getId() == id) {
                                        mReceiverRecyclerView.scrollToPosition(i);
                                        break;
                                    }
                                }
                            }
                        });
            }
        });
    }

    private void setSelectedReceiver(Receiver receiver) {
        if (mReceiverSelectionDialogListener != null) {
            mReceiverSelectionDialogListener.onReceiverSelected(receiver);
            dismiss();
        }
    }

    private class ReceiverHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private TextView mNameTextView;
        protected Receiver mReceiver;

        public ReceiverHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_simple_receiver, parent, false));

            itemView.setOnClickListener(this);
            mNameTextView = itemView.findViewById(R.id.receiver_name);
        }

        public void bind(Receiver receiver) {
            mReceiver = receiver;
            mNameTextView.setText(mReceiver.getName());
        }

        @Override
        public void onClick(View view) {
            setSelectedReceiver(mReceiver);
        }

    }

    private class ReceiverAdapter extends RecyclerView.Adapter<ReceiverSelectionDialogFragment.ReceiverHolder> {

        private List<Receiver> mReceivers = new ArrayList<>();

        public ReceiverAdapter() {
        }

        @Override
        public int getItemCount() {
            return mReceivers.size();
        }

        @Override
        public void onBindViewHolder(ReceiverSelectionDialogFragment.ReceiverHolder holder, int position) {
            Receiver receiver = mReceivers.get(position);
            holder.bind(receiver);
        }

        @Override
        public ReceiverSelectionDialogFragment.ReceiverHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            return new ReceiverSelectionDialogFragment.ReceiverHolder(layoutInflater, parent);
        }

        public void setItems(List<Receiver> receivers) {
            mReceivers.clear();
            mReceivers.addAll(receivers);
            notifyDataSetChanged();
        }
    }

}
