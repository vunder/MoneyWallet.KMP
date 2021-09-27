package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.CompoundButton
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.selection.ItemDetailsLookup
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.selection.StorageStrategy
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.dialogs.MyStableIdKeyProvider
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogReportReceiverSelectionBinding
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.recyclerView.diffCallbacks.ReceiverDiffCallback
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import java.util.regex.Pattern
import javax.inject.Inject

class BudgetReceiverSelectionDialogFragment : DialogFragment() {
    private var canHasEmptyReceiver = false
    private var includeEmptyReceiver = false
    private var tracker: SelectionTracker<Long>? = null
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
        (activity?.application as App).appComponent.inject(this)
        canHasEmptyReceiver = arguments?.getBoolean(ARG_CAN_HAS_EMPTY_RECEIVER, false) ?: false
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportReceiverSelectionBinding.inflate(LayoutInflater.from(context))
        setupDialog((savedInstanceState ?: arguments)!!)
        val dialog = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                val receivers: MutableList<Receiver?> = ArrayList()

                if (tracker != null && tracker!!.selection.size() != items!!.size || !includeEmptyReceiver) {
                    receivers.addAll(items!!.filter { tracker!!.selection.contains(it.id.toLong()) })
                }
                if (includeEmptyReceiver && tracker!!.selection.size() != items!!.size) {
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

    private fun checkUncheckAll(button: Button) {
        if (tracker != null) {
            if (button.id == R.id.uncheckAll) {
                tracker!!.clearSelection()
            } else if (button.id == R.id.checkAll) {
                val ids: MutableList<Long> = ArrayList(items!!.size)
                for ((id) in items!!) {
                    ids.add(id.toLong())
                }
                tracker!!.setItemsSelected(ids, true)
            }
        }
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
        val ids: MutableList<Int?> = ArrayList()
        if (bundle.containsKey(ARG_RECEIVERS)) {
            bundle.getString(ARG_RECEIVERS, "")
                .split(Pattern.quote(",").toRegex())
                .filter { it.isNotBlank() }
                .forEach { ids.add(if (it == "null") null else it.toInt()) }
        }

        includeEmptyReceiver = ids.contains(null) || ids.isEmpty()

        binding.includeEmptyReceiver.apply {
            setOnCheckedChangeListener { _, isChecked -> includeEmptyReceiverChecked(isChecked) }
            isChecked = includeEmptyReceiver
            visibility = if (canHasEmptyReceiver) View.VISIBLE else View.GONE
        }
        binding.checkAll.setOnClickListener { checkUncheckAll(it as Button) }
        binding.uncheckAll.setOnClickListener { checkUncheckAll(it as Button) }
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = adapter

        lifecycleScope.launch {
            database
                .receiverDao
                .allFlow
                .collectLatest { list ->
                    items = list
                    adapter.setItems(list)

                    if (list.isNotEmpty()) {
                        tracker = SelectionTracker.Builder(
                            "mySelection",
                            binding.recyclerView,
                            MyStableIdKeyProvider(binding.recyclerView),
                            object : ItemDetailsLookup<Long>() {
                                override fun getItemDetails(e: MotionEvent): ItemDetails<Long>? {
                                    val view = binding.recyclerView.findChildViewUnder(e.x, e.y)
                                    if (view != null) {
                                        val vh = binding.recyclerView.getChildViewHolder(view)
                                        if (vh != null) {
                                            return object : ItemDetails<Long>() {
                                                override fun getPosition(): Int {
                                                    return vh.bindingAdapterPosition
                                                }

                                                override fun getSelectionKey(): Long {
                                                    return vh.itemId
                                                }
                                            }
                                        }
                                    }
                                    return null
                                }
                            },
                            StorageStrategy.createLongStorage()
                        )
                            .build()

                        if (ids.isNotEmpty()) {
                            for (id in ids.filterNotNull()) {
                                tracker?.select(id.toLong())
                            }
                        } else {
                            list.forEach { tracker?.select(it.id.toLong()) }
                        }
                        tracker?.addObserver(object : SelectionTracker.SelectionObserver<Long>() {
                            override fun onItemStateChanged(key: Long, selected: Boolean) {}

                            override fun onSelectionChanged() {
                                raiseNoneSelected()
                            }
                        })
                        adapter.setTracker(tracker)
                    }
                    raiseNoneSelected()
                }
        }
        lifecycleScope.launchWhenStarted {
            binding.searchView.queryTextChangeFlow()
                .debounce(Settings.SEARCH_DELAY)
                .distinctUntilChanged()
                .flatMapMerge { database.receiverDao.getAllFlow(it) }
                .collectLatest(adapter::setItems)
        }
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
        private var receiver: Receiver? = null

        fun bind(receiver: Receiver?, selected: Boolean) {
            this.receiver = receiver
            checkBox.text = receiver?.name ?: getString(R.string.budget_receivers_empty)
            checkBox.isChecked = selected
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = receiver!!.id.toLong()
            if (isChecked) tracker!!.select(key) else tracker!!.deselect(key)
        }

        init {
            checkBox.setOnCheckedChangeListener(this)
        }
    }

    private inner class ReceiverAdapter : RecyclerView.Adapter<ReceiverHolder>() {
        private var mReceivers: List<Receiver> = ArrayList()

        private var mTracker: SelectionTracker<Long>? = null

        fun setTracker(tracker: SelectionTracker<Long>?) {
            mTracker = tracker
        }

        override fun getItemCount(): Int = mReceivers.size

        override fun onBindViewHolder(holder: ReceiverHolder, position: Int) {
            val receiver = mReceivers[position]
            if (mTracker != null)
                holder.bind(
                    receiver,
                    mTracker!!.isSelected(receiver.id.toLong())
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

        override fun getItemId(position: Int): Long {
            if (position < 0 || position >= this.itemCount) return -1
            return mReceivers[position].id.toLong()
        }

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
                        it?.id?.toString() ?: "null"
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
