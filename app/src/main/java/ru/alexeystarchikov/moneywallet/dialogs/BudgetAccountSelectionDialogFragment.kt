package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatCheckBox
import androidx.appcompat.widget.AppCompatTextView
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.reactivex.rxjava3.disposables.CompositeDisposable
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.DialogProjectSelectionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemSelectableAccountBinding
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.ArrayList
import java.util.regex.Pattern
import javax.inject.Inject

class BudgetAccountSelectionDialogFragment : DialogFragment() {
    private var mSelectionDialogListener: ((List<Account>) -> Unit)? = null
    private var mAdapter: AccountAdapter? = null
    private lateinit var mAccounts: List<Account>
    private val mCompositeDisposable = CompositeDisposable()

    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    fun setOnBudgetAccountSelectionDialogListener(listener: ((List<Account>) -> Unit)?) {
        mSelectionDialogListener = listener
    }

    private fun raiseSelection(accounts: List<Account>) {
        mSelectionDialogListener?.invoke(accounts)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogProjectSelectionBinding.inflate(LayoutInflater.from(context))
        setupDialog(binding, (savedInstanceState ?: arguments)!!)
        return AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                raiseSelection(mAccounts.filter { mAdapter!!.selected.contains(it.id) })
                dialogInterface.dismiss()
            }
            .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.cancel() }
            .create()
    }

    override fun onDestroy() {
        mCompositeDisposable.dispose()
        super.onDestroy()
    }

    private fun setupDialog(binding: DialogProjectSelectionBinding, bundle: Bundle) {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        val ids = ArrayList<Int>()
        if (bundle.containsKey(ARG_ACCOUNTS)) {
            ids.addAll(
                bundle.getString(ARG_ACCOUNTS, "").split(Pattern.quote(",").toRegex())
                    .map { it.toInt() })
        }
        mAdapter = AccountAdapter(ids)
        binding.recyclerView.adapter = mAdapter
        lifecycleScope.launchWhenStarted {
            mDatabase
                .accountDao
                .allFlow
                .collect { accounts ->
                    if (ids.isEmpty()) {
                        ids.addAll(accounts.map { it.id })
                    }
                    mAccounts = accounts
                    mAdapter!!.setItems(mAccounts)
                }
        }
        lifecycleScope.launchWhenStarted {
            binding.searchView.queryTextChangeFlow(this)
                .debounce(Settings.SEARCH_DELAY)
                .distinctUntilChanged()
                .collectLatest { queryAccounts(it) }
        }
    }

    private fun queryAccounts(searchText: String) {
        mDatabase
            .accountDao
            .getAll(searchText)
            .observe(this, { mAdapter!!.setItems(it) })
    }

    private interface AccountListener {
        fun onCheck(item: Account)
        fun onUncheck(item: Account)
    }

    private inner class AccountHolder(inflater: LayoutInflater, parent: ViewGroup) :
        RecyclerView.ViewHolder(
            ListItemSelectableAccountBinding.inflate(
                inflater,
                parent,
                false
            ).root
        ), View.OnClickListener {
        lateinit var account: Account
        private var selected = false
        private val mNameTextView: TextView = itemView.findViewById(R.id.name)
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.selector)
        private var mListener: AccountListener? = null

        fun bind(item: Account, selected: Boolean, listener: AccountListener?) {
            account = item
            this.selected = selected
            mListener = listener
            mNameTextView.text = item.name
            mNameTextView.setOnClickListener(this)
            mCheckBox.isChecked = selected
            mCheckBox.setOnClickListener(this)
            itemView.setOnClickListener {
                if (this.selected) {
                    mListener?.onCheck(account)
                } else {
                    mListener?.onUncheck(account)
                }
            }
        }

        fun unbind() {
            itemView.setOnClickListener(null)
            mNameTextView.setOnClickListener(null)
            mCheckBox.setOnClickListener(null)
        }

        override fun onClick(view: View) {
            if (view.javaClass == AppCompatTextView::class.java) {
                selected = !selected
                mCheckBox.isChecked = selected
                itemView.performClick()
            } else if (view.javaClass == AppCompatCheckBox::class.java) {
                selected = mCheckBox.isChecked
                itemView.performClick()
            }
        }

    }

    private inner class AccountAdapter(private val selectedItems: MutableList<Int>) :
        RecyclerView.Adapter<AccountHolder>() {
        private val accounts = ArrayList<Account>()

        override fun getItemCount(): Int {
            return accounts.size
        }

        override fun onBindViewHolder(holder: AccountHolder, position: Int) {
            val project = accounts[position]
            holder.bind(
                project,
                selectedItems.contains(project.id),
                object : AccountListener {
                    override fun onCheck(item: Account) {
                        val value = item.id
                        if (!selectedItems.contains(value)) selectedItems.add(value)
                    }

                    override fun onUncheck(item: Account) {
                        val value = item.id
                        if (selectedItems.contains(value)) selectedItems.remove(value)
                    }
                }
            )
        }

        override fun onViewRecycled(holder: AccountHolder) {
            holder.itemView.setOnClickListener(null)
            holder.unbind()
            super.onViewRecycled(holder)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AccountHolder {
            val layoutInflater = LayoutInflater.from(context)
            return AccountHolder(layoutInflater, parent)
        }

        fun setItems(items: List<Account>) {
            accounts.clear()
            accounts.addAll(items)
            notifyDataSetChanged()
        }

        val selected: List<Int>
            get() = selectedItems
    }

    companion object {
        private val ARG_ACCOUNTS =
            BudgetAccountSelectionDialogFragment::class.java.name + ".ACCOUNTS"

        fun newInstance(accounts: List<Account>?): BudgetAccountSelectionDialogFragment {
            val fragment = BudgetAccountSelectionDialogFragment()
            val args = Bundle()
            if (accounts != null && accounts.isNotEmpty()) {
                args.putString(ARG_ACCOUNTS, accounts.joinToString(",") {
                    it.id.toString()
                })
            }
            fragment.arguments = args
            return fragment
        }
    }
}
