package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.CompoundButton
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.selection.ItemDetailsLookup
import androidx.recyclerview.selection.ItemKeyProvider
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.selection.StorageStrategy
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.DialogReportReceiverSelectionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemReportReceiverBinding
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Receiver
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class BudgetReceiverSelectionDialogFragment : DialogFragment() {
    private var mCanHasEmptyReceiver = false
    private var mIncludeEmptyReceiver = false
    private lateinit var mTracker: SelectionTracker<String>
    private var mReceivers: List<Receiver> = emptyList()
    private var _binding: DialogReportReceiverSelectionBinding? = null
    private val binding get() = _binding!!
    private val mAdapter = ReceiverAdapter()

    @Inject
    lateinit var database: MoneyWalletDatabase

    private var okListener: (() -> Unit)? = null
    private var cancelListener: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mCanHasEmptyReceiver = arguments?.getBoolean(ARG_CAN_HAS_EMPTY_RECEIVER, false) ?: false
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportReceiverSelectionBinding.inflate(layoutInflater)
        setupDialog(savedInstanceState ?: arguments ?: Bundle())
        val dialog = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int -> okListener?.invoke() }
            .setNegativeButton(R.string.dialog_cancel) { _: DialogInterface?, _: Int -> cancelListener?.invoke() }
            .create()
        dialog.setOnShowListener { raiseNoneSelected() }
        return dialog
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun includeEmptyReceiverChecked(checked: Boolean) {
        mIncludeEmptyReceiver = checked
        raiseNoneSelected()
    }

    private fun raiseNoneSelected() {
        val somethingSelected =
            (mCanHasEmptyReceiver && mIncludeEmptyReceiver) || mTracker.hasSelection()
        if (dialog != null) {
            val button = (dialog as AlertDialog).getButton(AlertDialog.BUTTON_POSITIVE)
            if (button != null) {
                button.isEnabled = somethingSelected
            }
        }
    }

    private fun setupDialog(bundle: Bundle) {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = mAdapter

        val ids = ArrayList<UUID?>()
        if (bundle.containsKey(ARG_RECEIVERS)) {
            bundle.getStringArray(ARG_RECEIVERS)
                ?.filter { it.isNotBlank() }
                ?.forEach { ids.add(if (it == "null") null else it.toUUID()) }
        }

        mIncludeEmptyReceiver = ids.contains(null) || ids.isEmpty()

        mTracker = SelectionTracker.Builder(
            "BudgetReceiversSelector",
            binding.recyclerView,
            object : ItemKeyProvider<String>(SCOPE_MAPPED) {
                override fun getKey(position: Int): String =
                    mReceivers[position].id.asString()

                override fun getPosition(key: String): Int {
                    val id = key.toUUID()
                    return mReceivers.indexOfFirst { it.id == id }
                }
            },
            object : ItemDetailsLookup<String>() {
                override fun getItemDetails(e: MotionEvent): ItemDetails<String>? {
                    val view = binding.recyclerView.findChildViewUnder(e.x, e.y)
                    if (view != null) {
                        val vh = binding.recyclerView.getChildViewHolder(view)
                        if (vh is ReceiverHolder) {
                            return object : ItemDetails<String>() {
                                override fun getPosition(): Int =
                                    vh.bindingAdapterPosition

                                override fun getSelectionKey(): String =
                                    vh.mReceiver.id.asString()
                            }
                        }
                    }
                    return null
                }
            },
            StorageStrategy.createStringStorage()
        )
            .build()
        mTracker.addObserver(object : SelectionTracker.SelectionObserver<String>() {
            override fun onItemStateChanged(key: String, selected: Boolean) {}

            override fun onSelectionChanged() = raiseNoneSelected()
        })
        mAdapter.setTracker(mTracker)

        lifecycleScope.launch {
            database
                .receiverDao
                .all
                .collect { list ->
                    mReceivers = list
                    if (ids.isEmpty())
                        mTracker.setItemsSelected(mReceivers.map { it.id.asString() }, true)
                    else
                        ids.filterNotNull().forEach { mTracker.select(it.asString()) }
                    mAdapter.submitList(list)
                    raiseNoneSelected()
                }
        }
//        lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.STARTED) {
//                binding.searchView.queryTextChangeFlow()
//                    .debounce(Settings.SEARCH_DELAY)
//                    .distinctUntilChanged()
//                    .flatMapMerge {
//                        buttonsCaption()
//                        database.receiverDao.getAllFlow(it)
//                    }
//                    .collectLatest(mAdapter::setItems)
//            }
//        }
//        binding.searchView.setOnQueryTextFocusChangeListener { _, _ -> buttonsCaption() }

        binding.includeEmptyReceiver.apply {
            setOnCheckedChangeListener { _, isChecked -> includeEmptyReceiverChecked(isChecked) }
            isChecked = mIncludeEmptyReceiver
            visibility = if (mCanHasEmptyReceiver) View.VISIBLE else View.GONE
        }
        binding.checkAll.setOnClickListener {
            mTracker.setItemsSelected(mReceivers.map { it.id.asString() }, true)
            raiseNoneSelected()
        }
        binding.uncheckAll.setOnClickListener {
            mTracker.clearSelection()
            raiseNoneSelected()
        }
    }

    private fun getSelectedReceivers(): List<Receiver?> {
        val selected = mutableListOf<Receiver?>()
        if (!mIncludeEmptyReceiver || mReceivers.any { !mTracker.selection.contains(it.id.asString()) }) {
            if (mIncludeEmptyReceiver)
                selected.add(null)
            selected.addAll(mReceivers.filter { mTracker.selection.contains(it.id.asString()) })
        }
        return selected
    }

    private class ReceiverHolder(
        private val mTracker: SelectionTracker<String>,
        inflater: LayoutInflater,
        parent: ViewGroup
    ) : RecyclerView.ViewHolder(
        ListItemReportReceiverBinding.inflate(
            inflater,
            parent,
            false
        ).root
    ), CompoundButton.OnCheckedChangeListener {
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.checkBox)
        lateinit var mReceiver: Receiver

        fun bind(receiver: Receiver, selected: Boolean) {
            this.mReceiver = receiver
            mCheckBox.text = receiver.name
            mCheckBox.isChecked = selected
        }

        fun unbind() {
            mCheckBox.setOnCheckedChangeListener(null)
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = mReceiver.id.asString()
            if (isChecked) mTracker.select(key) else mTracker.deselect(key)
        }

        init {
            mCheckBox.setOnCheckedChangeListener(this)
        }
    }

    private class ReceiverAdapter : ListAdapter<Receiver, ReceiverHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<Receiver>() {
                override fun areItemsTheSame(oldItem: Receiver, newItem: Receiver) =
                    oldItem.id == newItem.id

                override fun areContentsTheSame(oldItem: Receiver, newItem: Receiver) =
                    oldItem.name == newItem.name && oldItem.description == newItem.description
            }
        }

        private lateinit var mTracker: SelectionTracker<String>

        fun setTracker(tracker: SelectionTracker<String>) {
            mTracker = tracker
        }

        override fun getItemId(position: Int): Long =
            getItem(position).run { id.mostSignificantBits xor id.leastSignificantBits }

        override fun onBindViewHolder(holder: ReceiverHolder, position: Int) {
            val receiver = getItem(position)
            holder.bind(
                receiver,
                mTracker.isSelected(receiver.id.asString())
            )
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReceiverHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return ReceiverHolder(mTracker, layoutInflater, parent)
        }

        override fun onViewRecycled(holder: ReceiverHolder) {
            holder.unbind()
            super.onViewRecycled(holder)
        }
    }

    companion object {
        private val ARG_CAN_HAS_EMPTY_RECEIVER =
            BudgetReceiverSelectionDialogFragment::class.java.name + ".CAN_HAS_EMPTY_RECEIVER"
        private val ARG_RECEIVERS =
            BudgetReceiverSelectionDialogFragment::class.java.name + ".RECEIVERS"

        fun select(
            fragmentManager: FragmentManager,
            receivers: List<Receiver?>,
            canHasEmptyReceiver: Boolean
        ) = channelFlow {
            BudgetReceiverSelectionDialogFragment().apply {
                okListener = { lifecycleScope.launch { channel.send(getSelectedReceivers()) } }
                cancelListener = { channel.close() }
                val args = Bundle().apply {
                    putBoolean(ARG_CAN_HAS_EMPTY_RECEIVER, canHasEmptyReceiver)
                }
                if (receivers.isNotEmpty()) {
                    args.putStringArray(
                        ARG_RECEIVERS,
                        receivers.map { it?.id?.asString() ?: "null" }.toTypedArray()
                    )
                }
                arguments = args
                show(
                    fragmentManager,
                    BudgetReceiverSelectionDialogFragment::class.java.name
                )
            }
            awaitClose()
        }
    }
}
