package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.R;

public class TransactionFieldsReorderDialogFragment extends DialogFragment {
    @BindView(R.id.recycler_view)
    RecyclerView recyclerView;

    private Unbinder unbinder;

    @NonNull
    @Override
    @SuppressWarnings("InflateParams")
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_transaction_fields_reorder, null, false);

        unbinder = ButterKnife.bind(this, view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        Adapter adapter = new Adapter();
        recyclerView.setAdapter(adapter);

        return new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setTitle("reorder fields")
                .setPositiveButton(R.string.dialog_ok, null)
                .setNegativeButton(R.string.dialog_cancel, null)
                .setView(view)
                .create();
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    private static class LayoutHolder extends RecyclerView.ViewHolder {
        LayoutHolder(LayoutInflater inflater, ViewGroup parent, int layoutId) {
            super(inflater.inflate(R.layout.list_item_transaction_fields_reorder, parent, false));

            LinearLayout container = itemView.findViewById(R.id.container_layout);
            inflater.inflate(layoutId, container, true);
        }
    }

    private class Adapter extends RecyclerView.Adapter<LayoutHolder> {
        private int[] layouts = new int[]{
                R.layout.transaction_field_date_time,
                R.layout.transaction_field_amount,
                R.layout.transaction_field_category,
                R.layout.transaction_field_receiver,
                R.layout.transaction_field_account,
                R.layout.transaction_field_confirmation_and_location,
                R.layout.transaction_field_memo,
                R.layout.transaction_field_project,
                R.layout.transaction_field_number,
                R.layout.transaction_field_contact
        };
        private List<Integer> items;

        Adapter() {
            items = new ArrayList<>(10);
            for (int i = 0; i < 10; ++i) {
                items.add(i);
            }
        }

        @NonNull
        @Override
        public LayoutHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new LayoutHolder(
                    LayoutInflater.from(getContext()),
                    parent,
                    layouts[viewType]
            );
        }

        @Override
        public void onBindViewHolder(@NonNull LayoutHolder holder, int position) {

        }

        @Override
        public int getItemViewType(int position) {
            return items.get(position);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }
}
