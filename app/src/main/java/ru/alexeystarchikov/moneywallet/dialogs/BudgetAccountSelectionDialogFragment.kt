package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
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
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class BudgetAccountSelectionDialogFragment : DialogFragment() {
    private var mAccounts: List<Account> = emptyList()
    private var mSelected = mutableSetOf<UUID>()
    private var _binding: DialogReportAccountSelectionBinding? = null
    private val binding get() = _binding!!
    private val mAdapter = AccountAdapter(::select, ::deselect, ::isSelected)

    @Inject
    lateinit var database: MoneyWalletDatabase

    private var okListener: (() -> Unit)? = null
    private var dismissListener: (() -> Unit)? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportAccountSelectionBinding.inflate(layoutInflater)
        setupDialog(savedInstanceState ?: arguments ?: Bundle())
        val dialog = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int -> okListener?.invoke() }
            .setNegativeButton(R.string.dialog_cancel, null)
            .create()
        dialog.setOnShowListener { raiseNoneSelected() }
        return dialog
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        dismissListener?.invoke()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun raiseNoneSelected() {
        if (dialog != null) {
            val button = (dialog as AlertDialog?)!!.getButton(AlertDialog.BUTTON_POSITIVE)
            if (button != null) {
                button.isEnabled = mSelected.isNotEmpty()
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

        lifecycleScope.launch {
            database
                .accountRepo
                .all
                .collect { list ->
                    mAccounts = list
                    if (ids.isEmpty())
                        mSelected.addAll(mAccounts.map { it.id })
                    else
                        mSelected.addAll(ids)
                    mAdapter.submitList(list)
                    raiseNoneSelected()
                }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.searchView.queryTextChangeFlow()
                    .debounce(Settings.SEARCH_DELAY)
                    .distinctUntilChanged()
                    .flatMapMerge { database.accountDao.query(it) }
                    .collect(mAdapter::submitList)
            }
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

    private fun getSelectedAccounts(): List<Account> {
        if (mSelected.size == mAccounts.size)
            return emptyList()
        return mAccounts.filter { mSelected.contains(it.id) }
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

    private class AccountHolder(
        private val mSelect: (UUID) -> Unit,
        private val mDeselect: (UUID) -> Unit,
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
            mCheckBox.setOnCheckedChangeListener(null)
            mAccount = account
            mCheckBox.text = account.name
            mCheckBox.isChecked = selected
            mCheckBox.setOnCheckedChangeListener(this)
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            if (isChecked) mSelect(mAccount.id) else mDeselect(mAccount.id)
        }
    }

    private class AccountAdapter(
        private val mSelect: (UUID) -> Unit,
        private val mDeselect: (UUID) -> Unit,
        private val mIsSelected: (UUID) -> Boolean
    ) : ListAdapter<Account, AccountHolder>(callback) {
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

        override fun getItemId(position: Int): Long =
            getItem(position).run { id.mostSignificantBits xor id.leastSignificantBits }

        override fun onBindViewHolder(holder: AccountHolder, position: Int) {
            val account = getItem(position)
            holder.bind(account, mIsSelected(account.id))
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AccountHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return AccountHolder(mSelect, mDeselect, layoutInflater, parent)
        }
    }

    companion object {
        private val ARG_ACCOUNTS =
            BudgetAccountSelectionDialogFragment::class.java.name + ".ACCOUNTS"

        fun select(fragmentManager: FragmentManager, accounts: List<Account>): Flow<List<Account>> =
            callbackFlow {
                BudgetAccountSelectionDialogFragment().apply {
                    okListener = { trySend(getSelectedAccounts()) }
                    dismissListener = { close() }
                    arguments = Bundle().apply {
                        if (accounts.isNotEmpty()) {
                            putStringArray(
                                ARG_ACCOUNTS,
                                accounts.map { it.id.asString() }.toTypedArray()
                            )
                        }
                    }
                    show(
                        fragmentManager,
                        BudgetAccountSelectionDialogFragment::class.java.name
                    )
                }
                awaitClose()
            }
    }
}
