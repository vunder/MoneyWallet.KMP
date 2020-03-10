package ru.alexeystarchikov.moneywallet.Reports.Dialogs;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.selection.ItemKeyProvider;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Objects;

public class MyStableIdKeyProvider extends ItemKeyProvider<Long> {
    private RecyclerView recyclerView;

    public MyStableIdKeyProvider(@NonNull RecyclerView recyclerView) {
        super(ItemKeyProvider.SCOPE_MAPPED);
        this.recyclerView = recyclerView;
    }

    @Nullable
    @Override
    public Long getKey(int position) {
        return Objects.requireNonNull(recyclerView.getAdapter()).getItemId(position);
    }

    @Override
    public int getPosition(@NonNull Long key) {
        RecyclerView.ViewHolder viewHolder = recyclerView.findViewHolderForItemId(key);
        return viewHolder != null ? viewHolder.getLayoutPosition() : RecyclerView.NO_POSITION;
    }
}
