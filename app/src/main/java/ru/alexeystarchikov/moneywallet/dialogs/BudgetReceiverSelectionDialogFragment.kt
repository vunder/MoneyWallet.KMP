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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.selection.ItemDetailsLookup
import androidx.recyclerview.selection.ItemKeyProvider
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.selection.StorageStrategy
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.databinding.DialogReportReceiverSelectionBinding
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import ru.alexeystarchikov.moneywallet.recyclerView.diffCallbacks.ReceiverDiffCallback
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class BudgetReceiverSelectionDialogFragment : DialogFragment() {
    private var canHasEmptyReceiver = false
    private var includeEmptyReceiver = false
    private var tracker: SelectionTracker<String>? = null
    private var items: List<Receiver>? = null
    private var okListener: ((List<Receiver?>) -> Unit)? = null
    private var cancelListener: (() -> Unit)? = null
    private var _binding: DialogReportReceiverSelectionBinding? = null
    private val binding get() = _binding!!
    private val adapter = ReceiverAdapter()

    @Inject
    lateinit var database: MoneyWalletDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        canHasEmptyReceiver = arguments?.getBoolean(ARG_CAN_HAS_EMPTY_RECEIVER, false) ?: false
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportReceiverSelectionBinding.inflate(layoutInflater)
        setupDialog((savedInstanceState ?: arguments)!!)
        val dialog = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                val receivers: MutableList<Receiver?> = ArrayList()

                if (tracker != null && (tracker!!.selection.size() != items!!.size || !includeEmptyReceiver)) {
                    receivers.addAll(items!!.filter {
                        tracker!!.selection.contains(
                            UUIDTypeConverter.fromUUID(
                                it.id
                            )
                        )
                    })
                }
                if (includeEmptyReceiver && (tracker == null || tracker!!.selection.size() != items!!.size)) {
                    receivers.add(null)
                }

                okListener?.invoke(receivers)
                dialogInterface.dismiss()
            }
            .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int ->
                cancelListener?.invoke()
                dialogInterface.cancel()
            }
            .create()
        dialog.setOnShowListener { raiseNoneSelected() }
        return dialog
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun includeEmptyReceiverChecked(checked: Boolean) {
        includeEmptyReceiver = checked
        raiseNoneSelected()
    }

    private fun raiseNoneSelected() {
        val none =
            (!canHasEmptyReceiver || !includeEmptyReceiver) && (tracker == null || !tracker!!.hasSelection())
        if (dialog != null) {
            val button = (dialog as AlertDialog?)!!.getButton(AlertDialog.BUTTON_POSITIVE)
            if (button != null) {
                button.isEnabled = !none
            }
        }
    }

    private fun setupDialog(bundle: Bundle) {
        val ids: MutableList<String?> = ArrayList()
        if (bundle.containsKey(ARG_RECEIVERS)) {
            bundle.getStringArray(ARG_RECEIVERS)
                ?.filter { it.isNotBlank() }
                ?.forEach { ids.add(if (it == "null") null else it) }
        }

        includeEmptyReceiver = ids.contains(null) || ids.isEmpty()

        binding.includeEmptyReceiver.apply {
            setOnCheckedChangeListener { _, isChecked -> includeEmptyReceiverChecked(isChecked) }
            isChecked = includeEmptyReceiver
            visibility = if (canHasEmptyReceiver) View.VISIBLE else View.GONE
        }
        binding.checkAll.setOnClickListener {
            tracker?.setItemsSelected(items!!.map { UUIDTypeConverter.fromUUID(it.id) }, true)
            raiseNoneSelected()
        }
        binding.uncheckAll.setOnClickListener {
            tracker?.clearSelection()
            raiseNoneSelected()
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = adapter
        binding.searchView.setOnQueryTextFocusChangeListener { _, _ -> buttonsCaption() }

        lifecycleScope.launch {
            database
                .receiverDao
                .all
                .collectLatest { list ->
                    items = list
                    adapter.setItems(list)

                    if (list.isNotEmpty()) {
                        tracker = SelectionTracker.Builder(
                            "mySelection",
                            binding.recyclerView,
                            object : ItemKeyProvider<String>(SCOPE_MAPPED) {
                                override fun getKey(position: Int): String =
                                    binding.recyclerView.adapter!!.getItemId(position).toString()

                                override fun getPosition(key: String): Int {
                                    val viewHolder =
                                        binding.recyclerView.findViewHolderForItemId(
                                            UUID.fromString(
                                                key
                                            )
                                                .let { it.mostSignificantBits xor it.leastSignificantBits })
                                    return viewHolder?.layoutPosition ?: RecyclerView.NO_POSITION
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
                                                    vh.receiver!!.id.asString()
                                            }
                                        }
                                    }
                                    return null
                                }
                            },
                            StorageStrategy.createStringStorage()
                        )
                            .build()

                        if (ids.isNotEmpty()) {
                            ids.filterNotNull().forEach { tracker?.select(it) }
                        } else {
                            list.forEach { tracker?.select(it.id.asString()) }
                        }
                        tracker?.addObserver(object : SelectionTracker.SelectionObserver<String>() {
                            override fun onItemStateChanged(key: String, selected: Boolean) {}

                            override fun onSelectionChanged() {
                                raiseNoneSelected()
                            }
                        })
                        adapter.setTracker(tracker)
                    }
                    raiseNoneSelected()
                }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.searchView.queryTextChangeFlow()
                    .debounce(Settings.SEARCH_DELAY)
                    .distinctUntilChanged()
                    .flatMapMerge {
                        buttonsCaption()
                        database.receiverDao.getAllFlow(it)
                    }
                    .collectLatest(adapter::setItems)
            }
        }
    }

    private fun buttonsCaption() {

    }

    private inner class ReceiverHolder(inflater: LayoutInflater, parent: ViewGroup) :
        RecyclerView.ViewHolder(
            inflater.inflate(
                R.layout.list_item_report_receiver,
                parent,
                false
            )
        ), CompoundButton.OnCheckedChangeListener {
        private val checkBox: CheckBox = itemView.findViewById(R.id.checkBox)
        var receiver: Receiver? = null

        fun bind(receiver: Receiver?, selected: Boolean) {
            this.receiver = receiver
            checkBox.text = receiver?.name ?: getString(R.string.budget_receivers_empty)
            checkBox.isChecked = selected
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = receiver!!.id.asString()
            if (isChecked) tracker!!.select(key) else tracker!!.deselect(key)
        }

        init {
            checkBox.setOnCheckedChangeListener(this)
        }
    }

    private inner class ReceiverAdapter : RecyclerView.Adapter<ReceiverHolder>() {
        private var mReceivers: List<Receiver> = ArrayList()

        private var mTracker: SelectionTracker<String>? = null

        fun setTracker(tracker: SelectionTracker<String>?) {
            mTracker = tracker
        }

        override fun getItemCount(): Int = mReceivers.size

        override fun onBindViewHolder(holder: ReceiverHolder, position: Int) {
            val receiver = mReceivers[position]
            if (mTracker != null)
                holder.bind(
                    receiver,
                    mTracker!!.isSelected(UUIDTypeConverter.fromUUID(receiver.id))
                )
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReceiverHolder {
            val layoutInflater = LayoutInflater.from(context)
            return ReceiverHolder(layoutInflater, parent)
        }

        fun setItems(receivers: List<Receiver>) {
            val diffResult = DiffUtil.calculateDiff(ReceiverDiffCallback(mReceivers, receivers))
            mReceivers = receivers.toList()
            diffResult.dispatchUpdatesTo(this)
        }

        override fun getItemId(position: Int): Long =
            mReceivers[position].run { id.mostSignificantBits xor id.leastSignificantBits }

        init {
            setHasStableIds(true)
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
        ): Flow<List<Receiver?>> {
            val channel = Channel<List<Receiver?>>()
            BudgetReceiverSelectionDialogFragment().apply {
                okListener = { channel.trySend(it) }
                cancelListener = { channel.close() }
                val args = Bundle().apply {
                    putBoolean(ARG_CAN_HAS_EMPTY_RECEIVER, canHasEmptyReceiver)
                }
                if (receivers.isNotEmpty()) {
                    args.putString(ARG_RECEIVERS, receivers.joinToString(",") {
                        it?.id?.asString() ?: "null"
                    })
                }
                arguments = args
                show(
                    fragmentManager,
                    BudgetReceiverSelectionDialogFragment::class.java.name
                )
            }
            return channel.receiveAsFlow()
        }
    }
}
