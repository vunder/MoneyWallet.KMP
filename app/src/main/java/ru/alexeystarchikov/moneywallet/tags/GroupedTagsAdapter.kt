package ru.alexeystarchikov.moneywallet.tags

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.exposed.StickyHeader
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler
import ru.alexeystarchikov.moneywallet.databinding.ListItemReceiverBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemReceiverHeaderBinding
import ru.alexeystarchikov.moneywallet.models.Tag

class GroupedTagsAdapter(
    private val onContextMenuHandler: (Tag) -> Unit
) : RecyclerView.Adapter<GroupedTagsAdapter.Holder>(), StickyHeaderHandler {
    private var items = emptyList<ListItem>()

    fun setItems(list: Map<String, List<Tag>>) {
        val items = ArrayList<ListItem>()
        list.forEach {
            items.add(GroupItem(it.key))
            items.addAll(it.value.map { x -> TagItem(x) })
        }

        val diffResult = DiffUtil.calculateDiff(ListItemDiffCallback(this.items, items))
        this.items = items.toList()
        diffResult.dispatchUpdatesTo(this)
    }

    override fun getItemViewType(position: Int): Int {
        return if (items[position].isHeader) 1 else 0
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            1 -> HeaderHolder(ListItemReceiverHeaderBinding.inflate(inflater, parent, false))
            else -> TagHolder(ListItemReceiverBinding.inflate(inflater, parent, false)).apply {
                itemView.setOnCreateContextMenuListener { _, _, _ ->
                    onContextMenuHandler.invoke(
                        tagItem.tag
                    )
                }
            }
        }
    }

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

    override fun getItemCount(): Int = items.size

    override fun getAdapterData(): List<*> = items

    open class ListItem(val isHeader: Boolean)
    class TagItem(val tag: Tag) : ListItem(false)
    class GroupItem(val title: String) : ListItem(true), StickyHeader

    open class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        open fun bind(item: ListItem) {}
    }

    class HeaderHolder(private val binding: ListItemReceiverHeaderBinding) : Holder(binding.root) {
        override fun bind(item: ListItem) {
            binding.receiverName.text = (item as GroupItem).title
        }
    }

    class TagHolder(private val binding: ListItemReceiverBinding) : Holder(binding.root) {
        lateinit var tagItem: TagItem

        override fun bind(item: ListItem) {
            tagItem = item as TagItem
            binding.receiverName.text = tagItem.tag.name
        }
    }

    private class ListItemDiffCallback(
        private val oldItems: List<ListItem>,
        private var newItems: List<ListItem>
    ) : DiffUtil.Callback() {
        override fun getOldListSize(): Int = oldItems.size

        override fun getNewListSize(): Int = newItems.size

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            if (oldItems[oldItemPosition].javaClass != newItems[newItemPosition].javaClass)
                return false

            if (oldItems[oldItemPosition] is GroupItem)
                return (oldItems[oldItemPosition] as GroupItem).title ==
                        (newItems[newItemPosition] as GroupItem).title

            if (oldItems[oldItemPosition] is TagItem)
                return (oldItems[oldItemPosition] as TagItem).tag.id ==
                        (newItems[newItemPosition] as TagItem).tag.id

            return false
        }

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val oldItem = oldItems[oldItemPosition]
            val newItem = newItems[newItemPosition]

            if (oldItem.javaClass != newItem.javaClass)
                return false

            if (oldItem is GroupItem)
                return oldItem.title ==
                        (newItem as GroupItem).title

            if (oldItem is TagItem)
                return oldItem.tag.name == (newItem as TagItem).tag.name

            return false
        }
    }
}
