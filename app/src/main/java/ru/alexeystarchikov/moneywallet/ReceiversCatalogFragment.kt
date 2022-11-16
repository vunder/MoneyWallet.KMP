package ru.alexeystarchikov.moneywallet

import android.annotation.SuppressLint
import android.app.Dialog
import android.os.Bundle
import android.view.*
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.StickyLayoutManager
import com.brandongogetap.stickyheaders.exposed.StickyHeader
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.FragmentCatalogsReceiversBinding
import ru.alexeystarchikov.moneywallet.databinding.ReceiverItemMenuBinding
import ru.alexeystarchikov.moneywallet.dialogs.ReceiverDialogFragment
import ru.alexeystarchikov.moneywallet.helpers.changeSearchViewTextColor
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import java.util.*
import javax.inject.Inject

class ReceiversCatalogFragment : FragmentBase(), MenuProvider {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var viewModel: ReceiversViewModel? = null
    private var _binding: FragmentCatalogsReceiversBinding? = null
    private val binding get() = _binding!!
    private var _currentId: UUID? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(
            requireActivity(),
            viewModelFactory
        )[ReceiversViewModel::class.java]
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentCatalogsReceiversBinding.inflate(inflater, container, false)
        val receiversAdapter = ReceiversAdapter { receiver ->
            requireActivity().supportFragmentManager.let {
                ReceiverMenuBottomSheetFragment.newInstance(receiver).apply {
                    onEdit = ::edit
                    onDelete = ::delete
                    show(it, tag)
                }
            }
        }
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
        binding.receiversAddReceiver.setOnClickListener {
            ReceiverDialogFragment.edit(
                parentFragmentManager,
                emptyGuid()
            ).subscribe()
        }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
        (binding.receiverRecyclerView.adapter as? ReceiversAdapter)?.let { adapter ->
            lifecycleScope.launchWhenStarted {
                viewModel?.receivers?.collect {
                    adapter.setItems(it)
                    if (_currentId != null) {
                        binding.receiverRecyclerView.smoothScrollToPosition(it.indexOfFirst { r -> r.id == _currentId })
                        _currentId = null
                    }
                }
            }
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_catalogs_receivers, menu)
        val searchView = menu.findItem(R.id.account_details_menu_search).actionView as SearchView
        requireContext().changeSearchViewTextColor(searchView)

        lifecycleScope.launchWhenStarted {
            searchView.collectLatestChange { searchText: String ->
                viewModel!!.setQuery(searchText)
            }
        }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        return false
    }

    private fun edit(receiver: Receiver) {
        ReceiverDialogFragment.edit(
            parentFragmentManager,
            receiver.id
        )
            .doOnSuccess { _currentId = it.id }
            .doOnComplete { _currentId = null }
            .subscribe()
    }

    private fun delete(receiver: Receiver) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.receiver_delete_title)
            .setMessage(
                getString(
                    R.string.receiver_delete_message,
                    receiver.name
                )
            )
            .setNegativeButton(R.string.dialog_no, null)
            .setPositiveButton(R.string.receiver_delete_button_yes) { _, _ ->
                viewModel?.delete(receiver)
            }
            .setCancelable(true)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private open class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        open fun bind(item: CustomItem) {}
    }

    private inner class ReceiverHolder(
        inflater: LayoutInflater,
        parent: ViewGroup?,
        onContextMenuHandler: (Receiver) -> Unit
    ) : Holder(inflater.inflate(R.layout.list_item_receiver, parent, false)) {
        private val nameTextView: TextView = itemView.findViewById(R.id.receiver_name)
        private lateinit var receiver: Receiver

        override fun bind(item: CustomItem) {
            receiver = (item as ReceiverItem).receiver
            nameTextView.text = item.title
        }

        init {
            itemView.setOnCreateContextMenuListener { _, _, _ -> onContextMenuHandler(receiver) }
        }
    }

    private class ReceiverHeaderHolder(inflater: LayoutInflater, parent: ViewGroup?) :
        Holder(inflater.inflate(R.layout.list_item_receiver_header, parent, false)) {
        private val nameTextView: TextView = itemView.findViewById(R.id.receiver_name)

        override fun bind(item: CustomItem) {
            nameTextView.text = item.title
        }
    }

    private open class CustomItem(
        var title: String? = null,
        var isHeader: Boolean = false
    )

    private class ReceiverItem(
        var receiver: Receiver
    ) : CustomItem(receiver.name, false)

    private class ReceiverHeaderItem(
        title: String
    ) : CustomItem(title, true), StickyHeader

    private inner class ReceiversAdapter(
        private val onContextMenuHandler: (Receiver) -> Unit
    ) : RecyclerView.Adapter<Holder>(), StickyHeaderHandler {
        private var items = emptyList<CustomItem>()

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            holder.bind(item)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val layoutInflater = LayoutInflater.from(context)
            return if (viewType == 0) ReceiverHolder(
                layoutInflater,
                parent,
                onContextMenuHandler
            ) else ReceiverHeaderHolder(layoutInflater, parent)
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
                if (title != tmpTitle) {
                    title = tmpTitle
                    newItems.add(ReceiverHeaderItem(title))
                }
                newItems.add(ReceiverItem(receiver))
            }
            val diffResult = DiffUtil.calculateDiff(CustomItemDiffCallback(items, newItems))
            items = newItems.toList()
            diffResult.dispatchUpdatesTo(this)
        }

        override fun getAdapterData(): List<*> = items

        private fun getTitle(name: String): String {
            val letter = name.trim { it <= ' ' }.substring(0, 1).uppercase(Locale.ROOT)[0]
            return if (Character.isLetter(letter)) letter.toString() else "#"
        }

        private inner class CustomItemDiffCallback(
            private val oldItems: List<CustomItem>,
            private val newItems: List<CustomItem>
        ) : DiffUtil.Callback() {
            override fun getOldListSize(): Int = oldItems.size

            override fun getNewListSize(): Int = newItems.size

            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                val oldItem = oldItems[oldItemPosition]
                val newItem = newItems[newItemPosition]
                return oldItem === newItem
            }

            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                val oldItem = oldItems[oldItemPosition]
                val newItem = newItems[newItemPosition]
                return oldItem.isHeader == newItem.isHeader && oldItem.title == newItem.title
            }
        }
    }

    class ReceiverMenuBottomSheetFragment(
        private val receiver: Receiver
    ) : BottomSheetDialogFragment() {
        var onEdit: ((Receiver) -> Unit)? = null
        var onDelete: ((Receiver) -> Unit)? = null

        override fun getTheme(): Int = R.style.BottomSheetDialogTheme

        override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
            BottomSheetDialog(requireContext(), theme)

        @SuppressLint("SetTextI18n")
        override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceState: Bundle?
        ): View {
            val binding = ReceiverItemMenuBinding.inflate(inflater, container, false)

            binding.name.text = receiver.name
            binding.edit.setOnClickListener { invoke(onEdit) }
            binding.delete.setOnClickListener { invoke(onDelete) }

            return binding.root
        }

        private fun invoke(function: ((Receiver) -> Unit)?) {
            lifecycleScope.launch {
                delay(200)
                function?.invoke(receiver)
                dismissAllowingStateLoss()
            }
        }

        companion object {
            fun newInstance(receiver: Receiver) = ReceiverMenuBottomSheetFragment(receiver)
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
