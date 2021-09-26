package ru.alexeystarchikov.moneywallet.recyclerView.diffCallbacks

import androidx.recyclerview.widget.DiffUtil
import ru.alexeystarchikov.moneywallet.models.Account

class AccountDiffCallback(
    val oldItems: List<Account>,
    var newItems: List<Account>
) : DiffUtil.Callback() {
    override fun getOldListSize(): Int =
        oldItems.size

    override fun getNewListSize(): Int =
        newItems.size

    override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
        oldItems[oldItemPosition].id == newItems[newItemPosition].id

    override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        val oldItem = oldItems[oldItemPosition]
        val newItem = newItems[newItemPosition]
        return oldItem.name == newItem.name
                && oldItem.description == newItem.description
                && oldItem.balance == newItem.balance
                && oldItem.isOpen == newItem.isOpen
                && oldItem.additionalInfo == newItem.additionalInfo
                && ((oldItem.image == null && newItem.image == null) || oldItem.image.contentEquals(
            newItem.image
        ))
    }
}
