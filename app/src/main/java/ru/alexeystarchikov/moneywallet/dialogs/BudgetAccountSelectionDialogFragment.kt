package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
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
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.dialogs.MyStableIdKeyProvider
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.DialogReportAccountSelectionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemSelectableAccountBinding
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.recyclerView.diffCallbacks.AccountDiffCallback
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.ArrayList
import java.util.regex.Pattern
import javax.inject.Inject

class BudgetAccountSelectionDialogFragment : DialogFragment() {
    private var tracker: SelectionTracker<Long>? = null
    private var items: List<Account>? = null
    private var okListener: ((List<Account>) -> Unit)? = null
    private var cancelListener: (() -> Unit)? = null
    private var _binding: DialogReportAccountSelectionBinding? = null
    private val binding get() = _binding!!
    private val adapter = AccountAdapter()

    @Inject
    lateinit var database: MoneyWalletDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportAccountSelectionBinding.inflate(layoutInflater)
        setupDialog((savedInstanceState ?: arguments)!!)
        val dialog = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                val accounts: MutableList<Account> = ArrayList()

                if (tracker?.selection?.size() != items!!.size) {
                    accounts.addAll(items!!.filter { tracker!!.selection.contains(it.id.toLong()) })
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
        val none = tracker == null || !tracker!!.hasSelection()
        if (dialog != null) {
            val button = (dialog as AlertDialog?)!!.getButton(AlertDialog.BUTTON_POSITIVE)
            if (button != null) {
                button.isEnabled = !none
            }
        }
    }

    private fun setupDialog(bundle: Bundle) {
        val ids: MutableList<Int?> = ArrayList()
        if (bundle.containsKey(ARG_ACCOUNTS)) {
            bundle.getString(ARG_ACCOUNTS, "")
                .split(Pattern.quote(",").toRegex())
                .filter { it.isNotBlank() }
                .forEach { ids.add(it.toInt()) }
        }

        binding.checkAll.setOnClickListener { checkUncheckAll(it as Button) }
        binding.uncheckAll.setOnClickListener { checkUncheckAll(it as Button) }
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
                .flatMapMerge { database.accountDao.query(it) }
                .collectLatest(adapter::setItems)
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
        private var account: Account? = null

        fun bind(item: Account, selected: Boolean) {
            account = item
            checkBox.text = item.name
            checkBox.isChecked = selected
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = account!!.id.toLong()
            if (isChecked) tracker!!.select(key) else tracker!!.deselect(key)
        }

        init {
            checkBox.setOnCheckedChangeListener(this)
        }
    }

    private inner class AccountAdapter : RecyclerView.Adapter<AccountHolder>() {
        private var accounts: List<Account> = ArrayList()
        private var mTracker: SelectionTracker<Long>? = null

        fun setTracker(tracker: SelectionTracker<Long>?) {
            mTracker = tracker
        }

        override fun getItemCount(): Int = accounts.size

        override fun onBindViewHolder(holder: AccountHolder, position: Int) {
            val account = accounts[position]
            if (mTracker != null)
                holder.bind(account, mTracker!!.isSelected(account.id.toLong()))
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AccountHolder {
            val layoutInflater = LayoutInflater.from(context)
            return AccountHolder(layoutInflater, parent)
        }

        fun setItems(items: List<Account>) {
            val diffResult = DiffUtil.calculateDiff(AccountDiffCallback(accounts, items))
            accounts = items.toList()
            diffResult.dispatchUpdatesTo(this)
        }

        override fun getItemId(position: Int): Long {
            if (position < 0 || position >= this.itemCount) return -1
            return accounts[position].id.toLong()
        }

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
                        it.id.toString()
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
