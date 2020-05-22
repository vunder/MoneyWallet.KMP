package ru.alexeystarchikov.moneywallet.Dialogs;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class TransactionFieldsReorderDialogFragment extends DialogFragment {
    @BindView(R.id.recycler_view)
    RecyclerView recyclerView;

    private Unbinder unbinder;
    private DialogInterface.OnClickListener onApplyListener;

    public void setOnApplyListener(DialogInterface.OnClickListener listener) {
        this.onApplyListener = listener;
    }

    @NonNull
    @Override
    @SuppressWarnings("InflateParams")
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_transaction_fields_reorder, null, false);

        unbinder = ButterKnife.bind(this, view);

        Adapter adapter = new Adapter(getContext());
        TouchHelper helper = new TouchHelper(adapter);
        ItemTouchHelper touchHelper = new ItemTouchHelper(helper);
        adapter.setTouchHelper(touchHelper);
        touchHelper.attachToRecyclerView(recyclerView);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        return new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setTitle(R.string.transaction_editor_reordering_fields)
                .setPositiveButton(R.string.dialog_ok, (di, w) -> {
                    adapter.saveOrder(getContext());
                    if (onApplyListener != null) {
                        onApplyListener.onClick(di, w);
                    }
                })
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
        ImageView imageView;

        LayoutHolder(LayoutInflater inflater, ViewGroup parent, int layoutId) {
            super(inflater.inflate(R.layout.list_item_transaction_fields_reorder, parent, false));

            imageView = itemView.findViewById(R.id.reorder_icon);
            LinearLayout container = itemView.findViewById(R.id.container_layout);
            inflater.inflate(layoutId, container, true);
        }
    }

    private class Adapter extends RecyclerView.Adapter<LayoutHolder> implements TouchHelper.ActionCompletionContract {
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
                R.layout.transaction_field_contact,
                R.layout.transaction_field_tags
        };
        private Map<String, Integer> map = new HashMap<String, Integer>() {{
            put("DatePicker", R.layout.transaction_field_date_time);
            put("AmountTextBox", R.layout.transaction_field_amount);
            put("CategorySelect", R.layout.transaction_field_category);
            put("ReceiverSelect", R.layout.transaction_field_receiver);
            put("AccountSelect", R.layout.transaction_field_account);
            put("ConfirmationAndLocation", R.layout.transaction_field_confirmation_and_location);
            put("MemoEdit", R.layout.transaction_field_memo);
            put("ProjectSelect", R.layout.transaction_field_project);
            put("NumberEdit", R.layout.transaction_field_number);
            put("ContactEdit", R.layout.transaction_field_contact);
            put("TagsEdit", R.layout.transaction_field_tags);
        }};
        private ItemTouchHelper touchHelper;

        Adapter(Context context) {
            if (context != null) {
                SharedPreferences orderPrefs = context.getSharedPreferences(PreferencesHelper.TRANSACTION_FIELDS_ORDER_CONTAINER, Context.MODE_PRIVATE);
                for (String key : map.keySet()) {
                    int position = orderPrefs.getInt(key, -1);
                    Integer id = map.get(key);
                    if (position >= 0 && id != null) {
                        layouts[position] = id;
                    }
                }
            }
        }

        @NonNull
        @Override
        public LayoutHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new LayoutHolder(
                    LayoutInflater.from(getContext()),
                    parent,
                    viewType
            );
        }

        @Override
        @SuppressLint("ClickableViewAccessibility")
        public void onBindViewHolder(@NonNull LayoutHolder holder, int position) {
            TextView dateView = holder.itemView.findViewById(R.id.transaction_edit_date);
            if (dateView != null) {
                DateFormat dateFormat = android.text.format.DateFormat.getDateFormat(getContext());
                dateView.setText(dateFormat.format(Calendar.getInstance(Locale.getDefault()).getTime()));
            }
            TextView timeView = holder.itemView.findViewById(R.id.transaction_edit_time);
            if (timeView != null) {
                DateFormat dateFormat = android.text.format.DateFormat.getTimeFormat(getContext());
                timeView.setText(dateFormat.format(Calendar.getInstance(Locale.getDefault()).getTime()));
            }

            holder.imageView.setOnLongClickListener(v -> true);
            holder.imageView.setOnTouchListener((view, motionEvent) -> {
                if (motionEvent.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    touchHelper.startDrag(holder);
                }
                return false;
            });
        }

        @Override
        public int getItemViewType(int position) {
            return layouts[position];
        }

        @Override
        public int getItemCount() {
            return layouts.length;
        }

        void setTouchHelper(ItemTouchHelper touchHelper) {
            this.touchHelper = touchHelper;
        }

        @Override
        public void onViewMoved(int oldPosition, int newPosition) {
            int x = layouts[oldPosition];
            layouts[oldPosition] = layouts[newPosition];
            layouts[newPosition] = x;
            notifyItemMoved(oldPosition, newPosition);
        }

        @Override
        public void onViewSwiped(int position) {

        }

        void saveOrder(Context context) {
            if (context == null)
                return;
            Map<Integer, String> reversedMap = new HashMap<>();
            for (String key : map.keySet()) {
                reversedMap.put(map.get(key), key);
            }
            SharedPreferences orderPrefs = context.getSharedPreferences(PreferencesHelper.TRANSACTION_FIELDS_ORDER_CONTAINER, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = orderPrefs.edit();
            editor.clear();
            for (int i = 0; i < layouts.length; ++i) {
                editor.putInt(reversedMap.get(layouts[i]), i);
            }
            editor.apply();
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
        public void onSelectedChanged(@Nullable RecyclerView.ViewHolder viewHolder, int actionState) {
            super.onSelectedChanged(viewHolder, actionState);

            if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && viewHolder != null) {
                viewHolder.itemView.setAlpha(0.5f);
            }
        }

        @Override
        public void clearView(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
            super.clearView(recyclerView, viewHolder);
            viewHolder.itemView.setAlpha(1.0f);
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
            super.onChildDraw(canvas, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
        }

        public interface ActionCompletionContract {
            void onViewMoved(int oldPosition, int newPosition);

            void onViewSwiped(int position);
        }

    }
}
