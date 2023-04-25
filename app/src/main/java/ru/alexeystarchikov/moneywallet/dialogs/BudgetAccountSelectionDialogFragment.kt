package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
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
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.DialogReportAccountSelectionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemSelectableAccountBinding
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import ru.alexeystarchikov.moneywallet.recyclerView.diffCallbacks.AccountDiffCallback
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import java.util.regex.Pattern
import javax.inject.Inject

@AndroidEntryPoint
class BudgetAccountSelectionDialogFragment : DialogFragment() {
    private var tracker: SelectionTracker<String>? = null
    private var items: List<Account>? = null
    private var okListener: ((List<Account>) -> Unit)? = null
    private var cancelListener: (() -> Unit)? = null
    private var _binding: DialogReportAccountSelectionBinding? = null
    private val binding get() = _binding!!
    private val adapter = AccountAdapter()

    @Inject
    lateinit var database: MoneyWalletDatabase

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportAccountSelectionBinding.inflate(layoutInflater)
        setupDialog((savedInstanceState ?: arguments)!!)
        val dialog = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                val accounts: MutableList<Account> = ArrayList()

                if (tracker?.selection?.size() != items!!.size) {
                    accounts.addAll(items!!.filter {
                        tracker!!.selection.contains(
                            UUIDTypeConverter.fromUUID(
                                it.id
                            )
                        )
                    })
                }

                okListener?.invoke(accounts)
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
        _binding = null
        super.onDestroyView()
    }

    private fun raiseNoneSelected() {
        val none = tracker == null || !tracker!!.hasSelection()
        if (dialog != null) {
            val button = (dialog as AlertDialog?)!!.getButton(AlertDialog.BUTTON_POSITIVE)
            if (button != null) {
                button.isEnabled = !none
            }
        }
    }

    private fun setupDialog(bundle: Bundle) {
        val ids: MutableList<String> = ArrayList()
        if (bundle.containsKey(ARG_ACCOUNTS)) {
            bundle.getString(ARG_ACCOUNTS, "")
                .split(Pattern.quote(",").toRegex())
                .filter { it.isNotBlank() }
                .forEach { ids.add(it) }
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

        lifecycleScope.launch {
            database
                .accountDao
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
                                    (binding.recyclerView.adapter as AccountAdapter).accounts[position].id.asString()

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
                                        if (vh is AccountHolder) {
                                            return object : ItemDetails<String>() {
                                                override fun getPosition(): Int {
                                                    return vh.bindingAdapterPosition
                                                }

                                                override fun getSelectionKey(): String {
                                                    return vh.account!!.id.asString()
                                                }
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
                            ids.forEach { tracker?.select(it) }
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
                    .flatMapMerge { database.accountDao.query(it) }
                    .collectLatest(adapter::setItems)
            }
        }
    }

    private inner class AccountHolder(inflater: LayoutInflater, parent: ViewGroup) :
        RecyclerView.ViewHolder(
            ListItemSelectableAccountBinding.inflate(
                inflater,
                parent,
                false
            ).root
        ), CompoundButton.OnCheckedChangeListener {
        private val checkBox: CheckBox = itemView.findViewById(R.id.checkBox)
        var account: Account? = null

        fun bind(item: Account, selected: Boolean) {
            account = item
            checkBox.text = item.name
            checkBox.isChecked = selected
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = account!!.id.asString()
            if (isChecked) tracker!!.select(key) else tracker!!.deselect(key)
        }

        init {
            checkBox.setOnCheckedChangeListener(this)
        }
    }

    private inner class AccountAdapter : RecyclerView.Adapter<AccountHolder>() {
        var accounts: List<Account> = ArrayList()
        private var mTracker: SelectionTracker<String>? = null

        fun setTracker(tracker: SelectionTracker<String>?) {
            mTracker = tracker
        }

        override fun getItemCount(): Int = accounts.size

        override fun onBindViewHolder(holder: AccountHolder, position: Int) {
            val account = accounts[position]
            if (mTracker != null)
                holder.bind(account, mTracker!!.isSelected(account.id.asString()))
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AccountHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return AccountHolder(layoutInflater, parent)
        }

        fun setItems(items: List<Account>) {
            val diffResult = DiffUtil.calculateDiff(AccountDiffCallback(accounts, items))
            accounts = items.toList()
            diffResult.dispatchUpdatesTo(this)
        }

        override fun getItemId(position: Int): Long =
            accounts[position].run { id.mostSignificantBits xor id.leastSignificantBits }

        init {
            setHasStableIds(true)
        }
    }

    companion object {
        private val ARG_ACCOUNTS =
            BudgetAccountSelectionDialogFragment::class.java.name + ".ACCOUNTS"

        fun select(fragmentManager: FragmentManager, accounts: List<Account>): Flow<List<Account>> {
            val channel = Channel<List<Account>>()
            BudgetAccountSelectionDialogFragment().apply {
                okListener = { channel.trySend(it) }
                cancelListener = { channel.close() }
                val args = Bundle().apply {
                }
                if (accounts.isNotEmpty()) {
                    args.putString(ARG_ACCOUNTS, accounts.joinToString(",") {
                        it.id.asString()
                    })
                }
                arguments = args
                show(
                    fragmentManager,
                    BudgetAccountSelectionDialogFragment::class.java.name
                )
            }
            return channel.receiveAsFlow()
        }
    }
}
