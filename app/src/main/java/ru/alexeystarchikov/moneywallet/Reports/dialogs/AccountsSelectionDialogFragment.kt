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
import io.reactivex.rxjava3.disposables.CompositeDisposable
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.databinding.DialogReportAccountSelectionBinding
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import javax.inject.Inject

class AccountsSelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var mNoneSelected: ((Boolean) -> Unit)? = null
    private var mOkListener: View.OnClickListener? = null
    private var mCancelListener: View.OnClickListener? = null
    private var viewModel: CustomReportViewModel? = null
    private var tracker: SelectionTracker<String>? = null
    private var items: List<Account>? = null
    private val compositeDisposable = CompositeDisposable()
    private var _binding: DialogReportAccountSelectionBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App?)?.appComponent?.inject(this)
        val reportsViewModel: ReportsViewModel =
            ViewModelProvider(requireActivity(), viewModelFactory).get(ReportsViewModel::class.java)
        val presenter = reportsViewModel.selectedReport.value
        if (presenter != null) {
            viewModel =
                ViewModelProvider(requireActivity(), viewModelFactory).get(presenter.ReportType)
            viewModel!!.setPresenter(presenter, requireActivity())
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportAccountSelectionBinding.inflate(LayoutInflater.from(context))
        setupDialog()
        val builder = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setTitle(R.string.report_settings_accounts)
            .setNegativeButton(R.string.dialog_cancel) { _: DialogInterface?, _: Int ->
                mCancelListener?.onClick(
                    null
                )
            }
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int ->
                mOkListener?.onClick(
                    null
                )
            }
        val dialog = builder.create()
        dialog.setOnShowListener { raiseNoneSelected() }
        return dialog
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        compositeDisposable.dispose()
    }

    private fun raiseNoneSelected() {
        mNoneSelected?.invoke(!(tracker?.hasSelection() ?: false))
    }

    private fun setupDialog() {
        binding.checkAll.setOnClickListener {
            tracker?.setItemsSelected(items!!.map { it.id.asString() }, true)
            raiseNoneSelected()
        }
        binding.uncheckAll.setOnClickListener {
            tracker?.clearSelection()
            raiseNoneSelected()
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        val adapter = AccountAdapter()
        binding.recyclerView.adapter = adapter
        lifecycleScope.launch {
            database.accountDao.all
                .collect { list ->
                    items = list
                    adapter.setItems(list)
                    tracker = SelectionTracker.Builder(
                        "mySelection",
                        binding.recyclerView,
                        object : ItemKeyProvider<String>(SCOPE_MAPPED) {
                            override fun getKey(position: Int): String =
                                (binding.recyclerView.adapter as AccountAdapter).accounts[position].id.asString()

                            override fun getPosition(key: String): Int {
                                val id = key.toUUID()
                                return (binding.recyclerView.adapter as AccountAdapter).accounts.indexOfFirst { it.id == id }
                            }
                        },
                        object : ItemDetailsLookup<String>() {
                            override fun getItemDetails(e: MotionEvent): ItemDetails<String>? {
                                val itemView = binding.recyclerView.findChildViewUnder(e.x, e.y)
                                if (itemView != null) {
                                    val vh = binding.recyclerView.getChildViewHolder(itemView)
                                    if (vh is AccountHolder) {
                                        return object : ItemDetails<String>() {
                                            override fun getPosition(): Int =
                                                vh.bindingAdapterPosition

                                            override fun getSelectionKey(): String =
                                                vh.account!!.id.asString()
                                        }
                                    }
                                }
                                return null
                            }
                        },
                        StorageStrategy.createStringStorage()
                    )
                        .build()

                    val ids = viewModel!!.configuration.accounts
                        ?: (if (arguments?.getBoolean(ARG_SEVERAL_ACCOUNTS) == true)
                            list.filter { it.isOpen }.take(3)
                        else
                            list).map { it.id }
                    ids.forEach { tracker?.select(it.asString()) }
                    tracker!!.addObserver(object : SelectionTracker.SelectionObserver<String?>() {
                        override fun onSelectionChanged() {
                            raiseNoneSelected()
                        }
                    })
                    adapter.setTracker(tracker)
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

    private fun saveState() {
        if (tracker != null) {
            if (tracker!!.selection.size() != items!!.size) {
                //Selected some accounts
                viewModel!!.configuration.accounts = tracker!!.selection.map { it.toUUID() }
            } else {
                //Selected all accounts
                viewModel!!.configuration.accounts = null
            }
        }
    }

    private inner class AccountHolder(inflater: LayoutInflater, parent: ViewGroup?) :
        RecyclerView.ViewHolder(
            inflater.inflate(
                R.layout.list_item_report_receiver,
                parent,
                false
            )
        ), CompoundButton.OnCheckedChangeListener {
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.checkBox)
        var account: Account? = null
        fun bind(account: Account, isActivated: Boolean) {
            this.account = account
            mCheckBox.text = account.name
            mCheckBox.isChecked = isActivated
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = account!!.id.asString()
            if (isChecked) tracker!!.select(key) else tracker!!.deselect(key)
            raiseNoneSelected()
        }

        init {
            mCheckBox.setOnCheckedChangeListener(this)
        }
    }

    private inner class AccountAdapter : RecyclerView.Adapter<AccountHolder>() {
        var accounts = emptyList<Account>()
        private var tracker: SelectionTracker<String>? = null
        fun setTracker(tracker: SelectionTracker<String>?) {
            this.tracker = tracker
        }

        override fun getItemCount(): Int {
            return accounts.size
        }

        override fun onBindViewHolder(holder: AccountHolder, position: Int) {
            val account = accounts[position]
            tracker?.let {
                holder.bind(account, it.isSelected(account.id.asString()))
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AccountHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return AccountHolder(layoutInflater, parent)
        }

        fun setItems(accounts: List<Account>) {
            val diffResult = DiffUtil.calculateDiff(AccountDiffCallback(this.accounts, accounts))
            this.accounts = accounts.toList()
            diffResult.dispatchUpdatesTo(this)
        }

//        override fun getItemId(position: Int): Long {
//            if (position < 0 || position >= this.itemCount) return -1
//            val account = accounts[position]
//            return account.id.toLong()
//        }

        init {
            setHasStableIds(true)
        }
    }

    private class AccountDiffCallback(
        val oldItems: List<Account>,
        var newItems: List<Account>
    ) : DiffUtil.Callback() {
        override fun getOldListSize(): Int = oldItems.size

        override fun getNewListSize(): Int = newItems.size

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
            oldItems[oldItemPosition].id == newItems[newItemPosition].id

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val oldItem = oldItems[oldItemPosition]
            val newItem = newItems[newItemPosition]
            return oldItem.name == newItem.name
        }
    }

    companion object {
        private const val ARG_SEVERAL_ACCOUNTS = "SEVERAL_ACCOUNTS"

        fun select(fragmentManager: FragmentManager?, severalAccounts: Boolean): Maybe<Unit> {
            return Maybe.create { s ->
                val dialog = AccountsSelectionDialogFragment()
                val args = Bundle().apply {
                    putBoolean(ARG_SEVERAL_ACCOUNTS, severalAccounts)
                }
                dialog.arguments = args
                dialog.mOkListener = View.OnClickListener {
                    dialog.saveState()
                    s.onSuccess(Unit)
                }
                dialog.mCancelListener = View.OnClickListener { s.onComplete() }
                dialog.mNoneSelected = { none ->
                    if (dialog.dialog != null) {
                        val button =
                            (dialog.dialog as AlertDialog?)!!.getButton(AlertDialog.BUTTON_POSITIVE)
                        if (button != null) {
                            button.isEnabled = !none
                        }
                    }
                }
                dialog.show(
                    fragmentManager!!,
                    AccountsSelectionDialogFragment::class.java.simpleName + Date().time
                )
            }
        }
    }
}
