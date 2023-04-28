package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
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
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.databinding.DialogReportReceiverSelectionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemReportReceiverBinding
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class BudgetReceiverSelectionDialogFragment : DialogFragment() {
    private var mCanHasEmptyReceiver = false
    private var mIncludeEmptyReceiver = false
    private var mReceivers: List<Receiver> = emptyList()
    private val mSelected = mutableSetOf<UUID>()
    private var _binding: DialogReportReceiverSelectionBinding? = null
    private val binding get() = _binding!!
    private val mAdapter = ReceiverAdapter(::select, ::deselect, ::isSelected)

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
            (mCanHasEmptyReceiver && mIncludeEmptyReceiver) || mSelected.isNotEmpty()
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

        lifecycleScope.launch {
            database
                .receiverDao
                .all
                .collect { list ->
                    mReceivers = list
                    if (ids.isEmpty()) {
                        mSelected.addAll(mReceivers.map { it.id })
                    } else {
                        mSelected.addAll(ids.filterNotNull())
                    }
                    mAdapter.submitList(list)
                    raiseNoneSelected()
                }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.searchView.queryTextChangeFlow()
                    .debounce(Settings.SEARCH_DELAY)
                    .distinctUntilChanged()
                    .flatMapMerge {
                        database.receiverDao.getAllFlow(it)
                    }
                    .collect(mAdapter::submitList)
            }
        }

        binding.includeEmptyReceiver.apply {
            setOnCheckedChangeListener { _, isChecked -> includeEmptyReceiverChecked(isChecked) }
            isChecked = mIncludeEmptyReceiver
            visibility = if (mCanHasEmptyReceiver) View.VISIBLE else View.GONE
        }
        binding.checkAll.setOnClickListener {
            mSelected.addAll(mAdapter.currentList.map { it.id })
            mAdapter.notifyItemRangeChanged(0, mAdapter.currentList.size)
            raiseNoneSelected()
        }
        binding.uncheckAll.setOnClickListener {
            mSelected.removeAll(mAdapter.currentList.map { it.id }.toSet())
            mAdapter.notifyItemRangeChanged(0, mAdapter.currentList.size)
            raiseNoneSelected()
        }
    }

    private fun getSelectedReceivers(): List<Receiver?> {
        val selected = mutableListOf<Receiver?>()
        if (!mIncludeEmptyReceiver || mSelected.size != mReceivers.size) {
            if (mIncludeEmptyReceiver)
                selected.add(null)
            selected.addAll(mReceivers.filter { mSelected.contains(it.id) })
        }
        return selected
    }

    private fun select(id: UUID) {
        mSelected.add(id)
        raiseNoneSelected()
    }

    private fun deselect(id: UUID) {
        mSelected.remove(id)
        raiseNoneSelected()
    }

    private fun isSelected(id: UUID): Boolean =
        mSelected.contains(id)

    private class ReceiverHolder(
        private val mSelect: (UUID) -> Unit,
        private val mDeselect: (UUID) -> Unit,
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
            mCheckBox.setOnCheckedChangeListener(null)
            this.mReceiver = receiver
            mCheckBox.text = receiver.name
            mCheckBox.isChecked = selected
            mCheckBox.setOnCheckedChangeListener(this)
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            if (isChecked) mSelect(mReceiver.id) else mDeselect(mReceiver.id)
        }
    }

    private class ReceiverAdapter(
        private val mSelect: (UUID) -> Unit,
        private val mDeselect: (UUID) -> Unit,
        private val mIsSelected: (UUID) -> Boolean
    ) : ListAdapter<Receiver, ReceiverHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<Receiver>() {
                override fun areItemsTheSame(oldItem: Receiver, newItem: Receiver) =
                    oldItem.id == newItem.id

                override fun areContentsTheSame(oldItem: Receiver, newItem: Receiver) =
                    oldItem.name == newItem.name && oldItem.description == newItem.description
            }
        }

        override fun getItemId(position: Int): Long =
            getItem(position).run { id.mostSignificantBits xor id.leastSignificantBits }

        override fun onBindViewHolder(holder: ReceiverHolder, position: Int) {
            val receiver = getItem(position)
            holder.bind(receiver, mIsSelected(receiver.id))
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReceiverHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return ReceiverHolder(mSelect, mDeselect, layoutInflater, parent)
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
