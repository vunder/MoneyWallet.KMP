package ru.alexeystarchikov.moneywallet.recyclerView.diffCallbacks

import androidx.recyclerview.widget.DiffUtil
import ru.alexeystarchikov.moneywallet.models.Receiver

class ReceiverDiffCallback(
    var oldItems: List<Receiver>,
    var newItems: List<Receiver>
) : DiffUtil.Callback() {
    override fun getOldListSize(): Int = oldItems.size

    override fun getNewListSize(): Int = newItems.size

    override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
        oldItems[oldItemPosition].id == newItems[newItemPosition].id

    override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
        oldItems[oldItemPosition].name == newItems[newItemPosition].name
                && oldItems[oldItemPosition].description == newItems[newItemPosition].description
}
