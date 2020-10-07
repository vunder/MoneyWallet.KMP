package ru.alexeystarchikov.moneywallet.tags

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.exposed.StickyHeader
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler
import ru.alexeystarchikov.moneywallet.databinding.ListItemReceiverBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemReceiverHeaderBinding
import ru.alexeystarchikov.moneywallet.models.Tag

class GroupedTagsAdapter : RecyclerView.Adapter<GroupedTagsAdapter.Holder>(), StickyHeaderHandler {
    private val items = mutableListOf<ListItem>()

    fun setItems(list: Map<String, List<Tag>>) {
        items.clear()
        list.forEach {
            items.add(GroupItem(it.key))
            items.addAll(it.value.map { x -> TagItem(x.name) })
        }
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int {
        return if (items[position].isHeader) 1 else 0
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            1 -> HeaderHolder(ListItemReceiverHeaderBinding.inflate(inflater, parent, false))
            else -> TagHolder(ListItemReceiverBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

    override fun getItemCount(): Int = items.size

    override fun getAdapterData(): List<*> = items

    open class ListItem(val isHeader: Boolean)
    class TagItem(val name: String) : ListItem(false)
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
        override fun bind(item: ListItem) {
            binding.receiverName.text = (item as TagItem).name
        }
    }
}
