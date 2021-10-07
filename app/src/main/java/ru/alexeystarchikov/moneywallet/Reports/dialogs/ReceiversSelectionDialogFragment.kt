package ru.alexeystarchikov.moneywallet.Reports.dialogs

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
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.selection.ItemDetailsLookup
import androidx.recyclerview.selection.ItemKeyProvider
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.selection.StorageStrategy
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.reactivex.rxjava3.core.Maybe
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapMerge
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogReportReceiverSelectionBinding
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.recyclerView.diffCallbacks.ReceiverDiffCallback
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import javax.inject.Inject

class ReceiversSelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var noneSelected: ((Boolean) -> Unit)? = null
    private var okListener: (() -> Unit)? = null
    private var cancelListener: (() -> Unit)? = null

    private var viewModel: CustomReportViewModel? = null
    private var canHasEmptyReceiver = false
    private var includeEmptyReceiver = false
    private var tracker: SelectionTracker<String>? = null
    private var items: List<Receiver>? = null
    private var _binding: DialogReportReceiverSelectionBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
        val reportsViewModel =
            ViewModelProvider(requireActivity(), viewModelFactory).get(ReportsViewModel::class.java)
        val presenter = reportsViewModel.selectedReport.value
        if (presenter != null) {
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory)[presenter.ReportType]
            viewModel?.setPresenter(presenter, requireActivity())
            includeEmptyReceiver = viewModel?.configuration?.considerEmptyReceiver() ?: false
        }
        canHasEmptyReceiver = arguments?.getBoolean(CAN_HAS_EMPTY_RECEIVER, true) ?: true
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportReceiverSelectionBinding.inflate(layoutInflater)
        setupDialog()
        val builder = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setTitle(R.string.report_settings_receivers)
            .setNegativeButton(R.string.dialog_cancel) { _: DialogInterface?, _: Int -> cancelListener?.invoke() }
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int -> okListener?.invoke() }
        val dialog = builder.create()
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
        noneSelected?.invoke((!canHasEmptyReceiver || !includeEmptyReceiver) && (tracker == null || !tracker!!.hasSelection()))
    }

    private fun setupDialog() {
        binding.includeEmptyReceiver.apply {
            setOnCheckedChangeListener { _, isChecked -> includeEmptyReceiverChecked(isChecked) }
            isChecked = includeEmptyReceiver
            visibility = if (canHasEmptyReceiver) View.VISIBLE else View.GONE
        }
        binding.checkAll.setOnClickListener {
            tracker?.setItemsSelected(items!!.map { it.id.asString() }, true)
            raiseNoneSelected()
        }
        binding.uncheckAll.setOnClickListener {
            tracker?.clearSelection()
            raiseNoneSelected()
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        val adapter = ReceiverAdapter()
        binding.recyclerView.adapter = adapter
        database.receiverDao
            .hasItems()
            .observe(this, { has: Boolean ->
                if (has) {
                    database.receiverDao
                        .all
                        .observe(this, { list: List<Receiver>? ->
                            if (list != null) {
                                items = list
                                adapter.setItems(list)
                                tracker = SelectionTracker.Builder(
                                    "mySelection",
                                    binding.recyclerView,
                                    object : ItemKeyProvider<String>(SCOPE_MAPPED) {
                                        override fun getKey(position: Int): String =
                                            (binding.recyclerView.adapter as ReceiverAdapter).receivers[position].id.asString()

                                        override fun getPosition(key: String): Int {
                                            val id = key.toUUID()
                                            return (binding.recyclerView.adapter as ReceiverAdapter).receivers.indexOfFirst { it.id == id }
                                        }
                                    },
                                    object : ItemDetailsLookup<String>() {
                                        override fun getItemDetails(e: MotionEvent): ItemDetails<String>? {
                                            val view =
                                                binding.recyclerView.findChildViewUnder(e.x, e.y)
                                            if (view != null) {
                                                val vh =
                                                    binding.recyclerView.getChildViewHolder(view)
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
                                val ids = viewModel!!.configuration.receivers
                                if (ids != null) {
                                    ids.forEach { tracker!!.select(it.asString()) }
                                } else {
                                    list.forEach { tracker!!.select(it.id.asString()) }
                                }
                                tracker!!.addObserver(object :
                                    SelectionTracker.SelectionObserver<String?>() {
                                    override fun onSelectionChanged() {
                                        raiseNoneSelected()
                                    }
                                })
                                adapter.setTracker(tracker)
                            }
                            raiseNoneSelected()
                        })
                } else {
                    val list: List<Receiver> = ArrayList()
                    adapter.setItems(list)
                    raiseNoneSelected()
                }
            })
        lifecycleScope.launchWhenStarted {
            binding.searchView.queryTextChangeFlow()
                .debounce(Settings.SEARCH_DELAY)
                .distinctUntilChanged()
                .flatMapMerge { database.receiverDao.getAllFlow(it) }
                .collectLatest(adapter::setItems)
        }
    }

    private fun saveState() {
        if (tracker != null) {
            if (tracker!!.selection.size() != items!!.size) {
                //Selected some tags
                viewModel!!.configuration.receivers = tracker!!.selection.map { it.toUUID() }
            } else {
                //Selected all receivers
                viewModel!!.configuration.receivers = null
            }
        }
        if (canHasEmptyReceiver) {
            viewModel!!.configuration.setConsiderEmptyReceiver(includeEmptyReceiver)
        }
    }

    private inner class ReceiverHolder(inflater: LayoutInflater, parent: ViewGroup?) :
        RecyclerView.ViewHolder(
            inflater.inflate(
                R.layout.list_item_report_receiver,
                parent,
                false
            )
        ), CompoundButton.OnCheckedChangeListener {
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.checkBox)
        var receiver: Receiver? = null

        fun bind(receiver: Receiver, isActivated: Boolean) {
            this.receiver = receiver
            mCheckBox.text = receiver.name
            mCheckBox.isChecked = isActivated
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = receiver!!.id.asString()
            if (isChecked) tracker!!.select(key) else tracker!!.deselect(key)
            raiseNoneSelected()
        }

        init {
            mCheckBox.setOnCheckedChangeListener(this)
        }
    }

    private inner class ReceiverAdapter : RecyclerView.Adapter<ReceiverHolder>() {
        var receivers: List<Receiver> = ArrayList()
        private var mTracker: SelectionTracker<String>? = null

        fun setTracker(tracker: SelectionTracker<String>?) {
            mTracker = tracker
        }

        override fun getItemCount(): Int {
            return receivers.size
        }

        override fun onBindViewHolder(holder: ReceiverHolder, position: Int) {
            val receiver = receivers[position]
            if (mTracker != null) {
                holder.bind(receiver, mTracker!!.isSelected(receiver.id.asString()))
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReceiverHolder {
            val layoutInflater = LayoutInflater.from(context)
            return ReceiverHolder(layoutInflater, parent)
        }

        fun setItems(receivers: List<Receiver>) {
            val diffResult = DiffUtil.calculateDiff(ReceiverDiffCallback(this.receivers, receivers))
            this.receivers = receivers.toList()
            diffResult.dispatchUpdatesTo(this)
        }

//        override fun getItemId(position: Int): Long {
//            if (position < 0 || position >= this.itemCount) return -1
//            return receivers[position].id.toLong()
//        }

        init {
            setHasStableIds(true)
        }
    }

    companion object {
        private const val CAN_HAS_EMPTY_RECEIVER = "CAN_HAS_EMPTY_RECEIVER"
        fun select(fragmentManager: FragmentManager?, canHasEmptyReceiver: Boolean): Maybe<Unit> {
            return Maybe.create { s ->
                val dialog = ReceiversSelectionDialogFragment()
                val args = Bundle()
                args.putBoolean(CAN_HAS_EMPTY_RECEIVER, canHasEmptyReceiver)
                dialog.arguments = args
                dialog.okListener = {
                    dialog.saveState()
                    s.onSuccess(Unit)
                }
                dialog.cancelListener = { s.onComplete() }
                dialog.noneSelected = { none: Boolean ->
                    if (dialog.dialog != null) {
                        val button =
                            (dialog.dialog as AlertDialog?)!!.getButton(AlertDialog.BUTTON_POSITIVE)
                        if (button != null) {
                            button.isEnabled = !none
                        }
                    }
                }
                dialog.show(fragmentManager!!, "ReportReceiversEditDialog")
            }
        }
    }
}
