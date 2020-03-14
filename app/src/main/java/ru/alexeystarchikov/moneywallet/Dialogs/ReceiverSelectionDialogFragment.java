package ru.alexeystarchikov.moneywallet.Dialogs;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.DialogFragment;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxSearchView;

import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class ReceiverSelectionDialogFragment extends DialogFragment {

    private static final String ARG_RECEIVER_ID = ReceiverSelectionDialogFragment.class.getName() + ".RECEIVER_ID";

    private ReceiverSelectionDialogFragment.ReceiverSelectionDialogListener mReceiverSelectionDialogListener;
    private RecyclerView mReceiverRecyclerView;
    private ReceiverSelectionDialogFragment.ReceiverAdapter mAdapter;
    @Inject
    MoneyWalletDatabase mDatabase;

    public interface ReceiverSelectionDialogListener {
        void onReceiverSelected(Receiver receiver);
    }

    public void setOnReceiverSelectionDialogListener(ReceiverSelectionDialogFragment.ReceiverSelectionDialogListener listener) {
        mReceiverSelectionDialogListener = listener;
    }

    public ReceiverSelectionDialogFragment() {
    }

    public static ReceiverSelectionDialogFragment newInstance(@Nullable Receiver receiver) {
        return newInstance(receiver != null ? receiver.getId() : null);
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

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
    }

    private CompositeDisposable mDisposable = new CompositeDisposable();

    @NonNull
    @Override
    @SuppressLint("InflateParams")
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_receiver_selection, null);
        setupDialog(view);

        return new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .create();
    }

    private void setupDialog(View dialogView) {
        mReceiverRecyclerView = dialogView.findViewById(R.id.recycler_view);
        mReceiverRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        mAdapter = new ReceiverSelectionDialogFragment.ReceiverAdapter();
        mReceiverRecyclerView.setAdapter(mAdapter);
        queryReceivers("");
        SearchView searchView = dialogView.findViewById(R.id.search_view);
        mDisposable.add(RxSearchView.queryTextChangeEvents(searchView)
                .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(this::queryReceivers));
        if (getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            if (preferences.getBoolean("activate_receiver_search", false)) {
                searchView.setIconified(false);
            }
        }
        Toolbar toolbar = dialogView.findViewById(R.id.toolbar);
        toolbar.inflateMenu(R.menu.menu_receiver_selection);
        MenuItem addMenuItem = toolbar.getMenu().findItem(R.id.receiver_add);
        addMenuItem.setOnMenuItemClickListener(menuItem -> {
            mDisposable.add(ReceiverDialogFragment.edit(getParentFragmentManager(), 0).subscribe(receiver -> {
                if (receiver != null) {
                    setSelectedReceiver(receiver);
                }
            }));
            return true;
        });
    }

    @Override
    public void onDestroy() {
        mReceiverSelectionDialogListener = null;
        mDisposable.dispose();
        super.onDestroy();
    }

    private void queryReceivers(String searchText) {
        if (getContext() != null) {
            mDatabase
                    .getReceiverDao()
                    .getAll(searchText)
                    .observe(this, list -> {
                        mAdapter.setItems(list);
                        if (getArguments() != null && getArguments().containsKey(ARG_RECEIVER_ID) && list != null) {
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
        Receiver mReceiver;

        ReceiverHolder(LayoutInflater inflater, ViewGroup parent) {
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

        ReceiverAdapter() {
        }

        @Override
        public int getItemCount() {
            return mReceivers.size();
        }

        @Override
        public void onBindViewHolder(@NonNull ReceiverSelectionDialogFragment.ReceiverHolder holder, int position) {
            Receiver receiver = mReceivers.get(position);
            holder.bind(receiver);
        }

        @NonNull
        @Override
        public ReceiverSelectionDialogFragment.ReceiverHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ReceiverSelectionDialogFragment.ReceiverHolder(layoutInflater, parent);
        }

        void setItems(List<Receiver> receivers) {
            mReceivers.clear();
            mReceivers.addAll(receivers);
            notifyDataSetChanged();
        }
    }

}
