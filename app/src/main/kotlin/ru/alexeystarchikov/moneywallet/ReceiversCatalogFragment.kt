package ru.alexeystarchikov.moneywallet

import android.content.DialogInterface
import android.os.Bundle
import android.view.*
import android.view.ContextMenu.ContextMenuInfo
import android.view.View.OnCreateContextMenuListener
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.StickyLayoutManager
import com.brandongogetap.stickyheaders.exposed.StickyHeader
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.Dialogs.ReceiverDialogFragment
import ru.alexeystarchikov.moneywallet.StringUtils.textChanged
import ru.alexeystarchikov.moneywallet.ViewModels.ReceiversViewModel
import ru.alexeystarchikov.moneywallet.databinding.FragmentCatalogsReceiversBinding
import ru.alexeystarchikov.moneywallet.models.Receiver
import java.util.*
import javax.inject.Inject

class ReceiversCatalogFragment : Fragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var viewModel: ReceiversViewModel? = null
    private var _binding: FragmentCatalogsReceiversBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(ReceiversViewModel::class.java)

    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        // Inflate the layout for this fragment
        _binding = FragmentCatalogsReceiversBinding.inflate(inflater, container, false)
        val receiversAdapter = ReceiversAdapter()
        val stickyLayoutManager = StickyLayoutManager(context, receiversAdapter).apply {
            elevateHeaders(true)
        }
        with(binding.receiverRecyclerView) {
            layoutManager = stickyLayoutManager
            adapter = receiversAdapter
            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                    if (newState == RecyclerView.SCROLL_STATE_IDLE) binding.receiversAddReceiver.show()
                    super.onScrollStateChanged(recyclerView, newState)
                }

                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    if (dy > 0 || dy < 0 && binding.receiversAddReceiver.isShown) binding.receiversAddReceiver.hide()
                }
            })
        }
        binding.receiversAddReceiver.setOnClickListener { ReceiverDialogFragment.edit(parentFragmentManager, 0).subscribe() }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val adapter = binding.receiverRecyclerView.adapter as ReceiversAdapter?
        if (adapter != null) {
            viewModel!!.receivers().observe(viewLifecycleOwner, { receivers: List<Receiver> -> adapter.setItems(receivers) })
        }
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        val position: Int
        val adapter = binding.receiverRecyclerView.adapter as ReceiversAdapter?
        if (adapter != null) {
            try {
                position = adapter.position
                if (position >= 0) {
                    val receiverItem = adapter.getItem(position) as ReceiverItem
                    when (item.itemId) {
                        R.id.receiver_item_menu_edit -> {
                            ReceiverDialogFragment.edit(parentFragmentManager, receiverItem.receiver.id).subscribe()
                            return true
                        }
                        R.id.receiver_item_menu_delete -> {
                            if (context != null) {
                                AlertDialog.Builder(requireContext())
                                    .setTitle(R.string.receiver_delete_title)
                                    .setMessage(getString(R.string.receiver_delete_message, receiverItem.receiver.name))
                                    .setNegativeButton(R.string.dialog_no, null)
                                    .setPositiveButton(R.string.receiver_delete_button_yes) { _: DialogInterface?, _: Int -> viewModel!!.delete(receiverItem.receiver) }
                                    .setCancelable(true)
                                    .show()
                            }
                            return true
                        }
                    }
                }
            } catch (ignored: Exception) {
            }
        }
        return super.onContextItemSelected(item)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private open class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        open fun bind(item: CustomItem) {}
    }

    private inner class ReceiverHolder(inflater: LayoutInflater, parent: ViewGroup?) : Holder(inflater.inflate(R.layout.list_item_receiver, parent, false)), OnCreateContextMenuListener {
        private val nameTextView: TextView
        var receiver: Receiver? = null
        override fun bind(item: CustomItem) {
            receiver = (item as ReceiverItem).receiver
            nameTextView.text = item.title
        }

        override fun onCreateContextMenu(contextMenu: ContextMenu?, view: View?, contextMenuInfo: ContextMenuInfo?) {
            if (activity != null) {
                val inflater = activity!!.menuInflater
                inflater.inflate(R.menu.context_menu_receiver_item, contextMenu)
            }
        }

        init {
            itemView.setOnCreateContextMenuListener(this)
            nameTextView = itemView.findViewById(R.id.receiver_name)
        }
    }

    private class ReceiverHeaderHolder(inflater: LayoutInflater, parent: ViewGroup?) : Holder(inflater.inflate(R.layout.list_item_receiver_header, parent, false)) {
        private val nameTextView: TextView = itemView.findViewById(R.id.receiver_name)

        override fun bind(item: CustomItem) {
            nameTextView.text = item.title
        }
    }

    private open class CustomItem {
        var title: String? = null
        var isHeader = false
    }

    private class ReceiverItem(var receiver: Receiver) : CustomItem() {
        init {
            title = receiver.name
            isHeader = false
        }
    }

    private class ReceiverHeaderItem(title: String?) : CustomItem(), StickyHeader {
        init {
            this.title = title
            isHeader = true
        }
    }

    private inner class ReceiversAdapter : RecyclerView.Adapter<Holder>(), StickyHeaderHandler {
        private var items: MutableList<CustomItem> = ArrayList<CustomItem>()

        var position = 0

        override fun getItemCount(): Int {
            return items.size
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            holder.bind(item)
            if (item.isHeader) {
                holder.itemView.setOnLongClickListener(null)
            } else {
                holder.itemView.setOnLongClickListener {
                    this.position = holder.bindingAdapterPosition
                    false
                }
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val layoutInflater = LayoutInflater.from(context)
            return if (viewType == 0) ReceiverHolder(layoutInflater, parent) else ReceiverHeaderHolder(layoutInflater, parent)
        }

        override fun getItemViewType(position: Int): Int {
            val item = items[position]
            return if (item.isHeader) 1 else 0
        }

        fun setItems(receivers: List<Receiver>) {
            val newItems: MutableList<CustomItem> = ArrayList()
            var title: String? = null
            for (receiver in receivers) {
                val tmpTitle = getTitle(receiver.name)
                if (textChanged(title, tmpTitle)) {
                    title = tmpTitle
                    newItems.add(ReceiverHeaderItem(title))
                }
                newItems.add(ReceiverItem(receiver))
            }
            val diffResult = DiffUtil.calculateDiff(MyDiffCallback(newItems, items))
            items = newItems
            diffResult.dispatchUpdatesTo(this)
        }

        override fun getAdapterData(): List<*> = items

        fun getItem(position: Int): CustomItem = items[position]

        private fun getTitle(name: String): String {
            val letter = name.trim { it <= ' ' }.substring(0, 1).toUpperCase(Locale.ROOT)[0]
            return if (Character.isLetter(letter)) letter.toString() else "#"
        }

        private inner class MyDiffCallback(var newItems: List<CustomItem>?, var oldItems: List<CustomItem>?) : DiffUtil.Callback() {
            override fun getOldListSize(): Int {
                return if (oldItems != null) oldItems!!.size else 0
            }

            override fun getNewListSize(): Int {
                return if (newItems != null) newItems!!.size else 0
            }

            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                val oldItem = oldItems!![oldItemPosition]
                val newItem = newItems!![newItemPosition]
                return oldItem === newItem
            }

            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                val oldItem = oldItems!![oldItemPosition]
                val newItem = newItems!![newItemPosition]
                return oldItem.isHeader == newItem.isHeader && !textChanged(oldItem.title, newItem.title)
            }
        }
    }

    companion object {
        fun newInstance(): ReceiversCatalogFragment {
            val fragment = ReceiversCatalogFragment()
            val args = Bundle()
            //        args.putInt(ARG_ACCOUNT_ID, accountId);
            fragment.arguments = args
            return fragment
        }
    }
}
