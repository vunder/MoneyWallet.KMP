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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.DialogReportAccountSelectionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemSelectableAccountBinding
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Account
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class BudgetAccountSelectionDialogFragment : DialogFragment() {
    private lateinit var mTracker: SelectionTracker<String>
    private var mAccounts: List<Account> = emptyList()
    private var _binding: DialogReportAccountSelectionBinding? = null
    private val binding get() = _binding!!
    private val mAdapter = AccountAdapter()

    @Inject
    lateinit var database: MoneyWalletDatabase

    private var okListener: (() -> Unit)? = null
    private var cancelListener: (() -> Unit)? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportAccountSelectionBinding.inflate(layoutInflater)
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

    private fun raiseNoneSelected() {
        if (dialog != null) {
            val button = (dialog as AlertDialog?)!!.getButton(AlertDialog.BUTTON_POSITIVE)
            if (button != null) {
                button.isEnabled = mTracker.hasSelection()
            }
        }
    }

    private fun setupDialog(bundle: Bundle) {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = mAdapter

        val ids: MutableList<UUID> = ArrayList()
        if (bundle.containsKey(ARG_ACCOUNTS)) {
            bundle.getStringArray(ARG_ACCOUNTS)
                ?.filter { it.isNotBlank() }
                ?.forEach { ids.add(it.toUUID()) }
        }

        mTracker = SelectionTracker.Builder(
            "BudgetAccountsSelector",
            binding.recyclerView,
            object : ItemKeyProvider<String>(SCOPE_MAPPED) {
                override fun getKey(position: Int): String =
                    mAccounts[position].id.asString()

                override fun getPosition(key: String): Int {
                    val id = key.toUUID()
                    return mAccounts.indexOfFirst { it.id == id }
                }
            },
            object : ItemDetailsLookup<String>() {
                override fun getItemDetails(e: MotionEvent): ItemDetails<String>? {
                    val view = binding.recyclerView.findChildViewUnder(e.x, e.y)
                    if (view != null) {
                        val vh = binding.recyclerView.getChildViewHolder(view)
                        if (vh is AccountHolder) {
                            return object : ItemDetails<String>() {
                                override fun getPosition(): Int = vh.bindingAdapterPosition

                                override fun getSelectionKey(): String = vh.mAccount.id.asString()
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
                .accountRepo
                .all
                .collect { list ->
                    mAccounts = list
                    if (ids.isEmpty())
                        mTracker.setItemsSelected(mAccounts.map { it.id.asString() }, true)
                    else
                        ids.forEach { mTracker.select(it.asString()) }
                    mAdapter.submitList(list)
                    raiseNoneSelected()
                }
        }
//        lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.STARTED) {
//                binding.searchView.queryTextChangeFlow()
//                    .debounce(Settings.SEARCH_DELAY)
//                    .distinctUntilChanged()
//                    .flatMapMerge { database.accountDao.query(it) }
//                    .collectLatest(mAdapter::submitList)
//            }
//        }
        binding.checkAll.setOnClickListener {
            mTracker.setItemsSelected(mAccounts.map { it.id.asString() }, true)
            raiseNoneSelected()
        }
        binding.uncheckAll.setOnClickListener {
            mTracker.clearSelection()
            raiseNoneSelected()
        }
    }

    private fun getSelectedAccounts(): List<Account> {
        val selected = mutableListOf<Account>()
        if (mAccounts.any { !mTracker.selection.contains(it.id.asString()) })
            selected.addAll(mAccounts.filter { mTracker.selection.contains(it.id.asString()) })
        return selected
    }

    private class AccountHolder(
        private val mTracker: SelectionTracker<String>,
        inflater: LayoutInflater,
        parent: ViewGroup
    ) : RecyclerView.ViewHolder(
        ListItemSelectableAccountBinding.inflate(
            inflater,
            parent,
            false
        ).root
    ), CompoundButton.OnCheckedChangeListener {
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.checkBox)
        lateinit var mAccount: Account

        fun bind(account: Account, selected: Boolean) {
            mAccount = account
            mCheckBox.text = account.name
            mCheckBox.isChecked = selected
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = mAccount.id.asString()
            if (isChecked) mTracker.select(key) else mTracker.deselect(key)
        }

        init {
            mCheckBox.setOnCheckedChangeListener(this)
        }
    }

    private class AccountAdapter : ListAdapter<Account, AccountHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<Account>() {
                override fun areItemsTheSame(oldItem: Account, newItem: Account) =
                    oldItem.id == newItem.id

                override fun areContentsTheSame(oldItem: Account, newItem: Account) =
                    oldItem.name == newItem.name
                            && oldItem.description == newItem.description
                            && oldItem.balance == newItem.balance
                            && oldItem.isOpen == newItem.isOpen
                            && oldItem.additionalInfo == newItem.additionalInfo
                            && ((oldItem.image == null && newItem.image == null) || oldItem.image.contentEquals(
                        newItem.image
                    ))
            }
        }

        private lateinit var mTracker: SelectionTracker<String>

        fun setTracker(tracker: SelectionTracker<String>) {
            mTracker = tracker
        }

        override fun getItemId(position: Int): Long =
            getItem(position).run { id.mostSignificantBits xor id.leastSignificantBits }

        override fun onBindViewHolder(holder: AccountHolder, position: Int) {
            val account = getItem(position)
            holder.bind(account, mTracker.isSelected(account.id.asString()))
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AccountHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return AccountHolder(mTracker, layoutInflater, parent)
        }
    }

    companion object {
        private val ARG_ACCOUNTS =
            BudgetAccountSelectionDialogFragment::class.java.name + ".ACCOUNTS"

        fun select(fragmentManager: FragmentManager, accounts: List<Account>): Flow<List<Account>> {
            val channel = Channel<List<Account>>()
            BudgetAccountSelectionDialogFragment().apply {
                okListener = { channel.trySend(getSelectedAccounts()) }
                cancelListener = { channel.close() }
                arguments = Bundle().apply {
                    if (accounts.isNotEmpty()) {
                        putString(ARG_ACCOUNTS, accounts.joinToString(",") {
                            it.id.asString()
                        })
                    }
                }
                show(
                    fragmentManager,
                    BudgetAccountSelectionDialogFragment::class.java.name
                )
            }
            return channel.receiveAsFlow()
        }
    }
}
