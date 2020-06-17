package ru.alexeystarchikov.moneywallet.Preferences;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Canvas;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ru.alexeystarchikov.moneywallet.DataExport.ExportField;
import ru.alexeystarchikov.moneywallet.R;

public class CsvFieldsOrderDialogFragment extends DialogFragment {
    private FieldsAdapter adapter;

    @NonNull
    @Override
    @SuppressWarnings("InflateParams")
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_csv_fields_roder, null, false);
        RecyclerView recyclerView = view.findViewById(R.id.recycler_view);
        adapter = new FieldsAdapter();
        TouchHelper helper = new TouchHelper(adapter);
        ItemTouchHelper touchHelper = new ItemTouchHelper(helper);
        adapter.setTouchHelper(touchHelper);
        touchHelper.attachToRecyclerView(recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        return new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setPositiveButton(R.string.dialog_ok, (di, w) -> saveOrder())
                .setNegativeButton(R.string.dialog_cancel, null)
                .setView(view)
                .create();
    }

    private void saveOrder() {
        Map<ExportField, Boolean> map = new LinkedHashMap<>();
        for (ExportField field : this.adapter.items) {
            map.put(field, this.adapter.map.get(field));
        }
        ExportField.setFieldsOrder(getContext(), map);
    }

    private class FieldsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> implements TouchHelper.ActionCompletionContract {
        private Map<ExportField, Boolean> map;
        private List<ExportField> items;
        private ItemTouchHelper touchHelper;
        private Map<ExportField, Integer> textMap = new HashMap<ExportField, Integer>() {{
            put(ExportField.Account, R.string.AccountText);
            put(ExportField.Date, R.string.DateText);
            put(ExportField.Number, R.string.NumberText);
            put(ExportField.Category, R.string.CategoryText);
            put(ExportField.Receiver, R.string.ReceiverText);
            put(ExportField.Project, R.string.ProjectText);
            put(ExportField.Amount, R.string.AmountText);
            put(ExportField.Confirmation, R.string.IsConfirmedText);
            put(ExportField.Notes, R.string.MemoText);
            put(ExportField.Tags, R.string.transaction_editor_field_tags);
            put(ExportField.Location, R.string.transaction_set_location);
        }};

        FieldsAdapter() {
            map = ExportField.getFieldsOrder(getContext());
            items = new ArrayList<>(map.keySet());
        }

        void setTouchHelper(ItemTouchHelper touchHelper) {
            this.touchHelper = touchHelper;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View itemView = LayoutInflater.from(getContext()).inflate(R.layout.list_item_export_field, parent, false);
            return new RecyclerView.ViewHolder(itemView) {
            };
        }

        @Override
        @SuppressLint("ClickableViewAccessibility")
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            CheckBox checkBox = holder.itemView.findViewById(R.id.checkBox);
            checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                int p = holder.getBindingAdapterPosition();
                map.put(items.get(p), isChecked);
            });
            ExportField key = items.get(position);
            Integer title = textMap.get(key);
            checkBox.setText(title != null ? getString(title) : key.toString());
            Boolean state = map.get(key);
            checkBox.setChecked(state != null ? state : true);
            ImageView reorderImageView = holder.itemView.findViewById(R.id.reorder);
            reorderImageView.setOnLongClickListener(v -> true);
            reorderImageView.setOnTouchListener((view, motionEvent) -> {
                if (motionEvent.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    touchHelper.startDrag(holder);
                }
                return false;
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        @Override
        public void onViewMoved(int oldPosition, int newPosition) {
            items.add(newPosition, items.remove(oldPosition));
            notifyItemMoved(oldPosition, newPosition);
        }

        @Override
        public void onViewSwiped(int position) {

        }
    }

    private static class TouchHelper extends ItemTouchHelper.Callback {
        private ActionCompletionContract contract;

        TouchHelper(ActionCompletionContract contract) {
            this.contract = contract;
        }

        @Override
        public int getMovementFlags(@NonNull RecyclerView recyclerView,
                                    @NonNull RecyclerView.ViewHolder viewHolder) {
            int dragFlags = ItemTouchHelper.UP | ItemTouchHelper.DOWN;
            int swipeFlags = 0;//ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT;
            return makeMovementFlags(dragFlags, swipeFlags);
        }

        @Override
        public boolean onMove(@NonNull RecyclerView recyclerView,
                              @NonNull RecyclerView.ViewHolder viewHolder,
                              @NonNull RecyclerView.ViewHolder target) {
            contract.onViewMoved(viewHolder.getBindingAdapterPosition(), target.getBindingAdapterPosition());
            return true;
        }

        @Override
        public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
            contract.onViewSwiped(viewHolder.getBindingAdapterPosition());
        }

        @Override
        public boolean isLongPressDragEnabled() {
            return false;
        }

        @Override
        public void onChildDraw(@NonNull Canvas canvas,
                                @NonNull RecyclerView recyclerView,
                                @NonNull RecyclerView.ViewHolder viewHolder,
                                float dX,
                                float dY,
                                int actionState,
                                boolean isCurrentlyActive) {
            if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
                float alpha = 1 - (Math.abs(dX) / recyclerView.getWidth());
                viewHolder.itemView.setAlpha(alpha);
            }
            super.onChildDraw(canvas, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
        }

        public interface ActionCompletionContract {
            void onViewMoved(int oldPosition, int newPosition);

            void onViewSwiped(int position);
        }
    }
}
