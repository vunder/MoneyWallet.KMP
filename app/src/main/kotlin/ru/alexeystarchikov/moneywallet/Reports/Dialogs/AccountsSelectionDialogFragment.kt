package ru.alexeystarchikov.moneywallet.Reports.Dialogs

import android.annotation.SuppressLint
import android.app.AlertDialog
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
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.selection.ItemDetailsLookup
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.selection.StorageStrategy
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import butterknife.BindView
import butterknife.ButterKnife
import butterknife.OnClick
import butterknife.Unbinder
import io.reactivex.Maybe
import io.reactivex.MaybeEmitter
import io.reactivex.disposables.CompositeDisposable
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Models.Account
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import java.util.*
import javax.inject.Inject

class AccountsSelectionDialogFragment : DialogFragment() {
    private interface NoneSelected {
        fun noneSelected(none: Boolean)
    }

    @Inject
    lateinit var database: MoneyWalletDatabase
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var mNoneSelected: NoneSelected? = null
    private var mOkListener: View.OnClickListener? = null
    private var mCancelListener: View.OnClickListener? = null

    private var viewModel: CustomReportViewModel? = null
    private var tracker: SelectionTracker<Long>? = null
    private var items: List<Account>? = null
    private val compositeDisposable = CompositeDisposable()
    private var unbinder: Unbinder? = null

    @BindView(R.id.recycler_view)
    lateinit var recyclerView: RecyclerView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App?)?.appComponent?.inject(this)
        val reportsViewModel: ReportsViewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(ReportsViewModel::class.java)
        val presenter = reportsViewModel.selectedReport.value
        if (presenter != null) {
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(presenter.ReportType)
            viewModel!!.setPresenter(presenter, activity)
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        @SuppressLint("InflateParams") val view = LayoutInflater.from(context).inflate(R.layout.dialog_report_account_selection, null, false)
        unbinder = ButterKnife.bind(this, view)
        setupDialog(view)
        val builder = AlertDialog.Builder(context)
                .setCancelable(true)
                .setView(view)
                .setTitle(R.string.report_settings_accounts)
                .setNegativeButton(R.string.dialog_cancel) { di: DialogInterface?, what: Int -> mCancelListener?.onClick(null) }
                .setPositiveButton(R.string.dialog_ok) { di: DialogInterface?, what: Int -> mOkListener?.onClick(null) }
        val dialog = builder.create()
        dialog.setOnShowListener { di: DialogInterface? -> raiseNoneSelected() }
        return dialog
    }

    override fun onDestroyView() {
        unbinder!!.unbind()
        compositeDisposable.dispose()
        super.onDestroyView()
    }

    @OnClick(R.id.checkAll, R.id.uncheckAll)
    fun checkUncheckAll(button: Button) {
        if (tracker != null) {
            if (button.id == R.id.uncheckAll) {
                tracker!!.clearSelection()
            } else if (button.id == R.id.checkAll) {
                val ids: MutableList<Long> = ArrayList(items!!.size)
                for (account in items!!) {
                    ids.add(account.id.toLong())
                }
                tracker!!.setItemsSelected(ids, true)
            }
        }
        raiseNoneSelected()
    }

    private fun raiseNoneSelected() {
        if (mNoneSelected != null) {
            mNoneSelected!!.noneSelected(tracker == null || !tracker!!.hasSelection())
        }
    }

    private fun setupDialog(view: View) {
        recyclerView = view.findViewById(R.id.recycler_view)
        recyclerView.setLayoutManager(LinearLayoutManager(context))
        val adapter = AccountAdapter()
        recyclerView.setAdapter(adapter)
        database.accountDao
                .all
                .observe(this, Observer { list: List<Account>? ->
                    if (list != null) {
                        items = list
                        adapter.setItems(list)
                        tracker = SelectionTracker.Builder(
                                "mySelection",
                                recyclerView,
                                MyStableIdKeyProvider(recyclerView),
                                object : ItemDetailsLookup<Long>() {
                                    override fun getItemDetails(e: MotionEvent): ItemDetails<Long>? {
                                        val itemView = recyclerView.findChildViewUnder(e.x, e.y)
                                        if (itemView != null) {
                                            val vh = recyclerView.getChildViewHolder(itemView)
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
                                StorageStrategy.createLongStorage())
                                .build()
                        val ids = viewModel!!.configuration.accounts
                        if (ids != null) {
                            for (id in ids) {
                                tracker!!.select(id.toLong())
                            }
                        } else {
                            for (i in list.indices) {
                                tracker!!.select(list[i].id.toLong())
                            }
                        }
                        tracker!!.addObserver(object : SelectionTracker.SelectionObserver<Long?>() {
                            override fun onSelectionChanged() {
                                raiseNoneSelected()
                            }
                        })
                        adapter.setTracker(tracker)
                        raiseNoneSelected()
                    }
                })
    }

    private fun saveState() {
        if (tracker != null) {
            if (tracker!!.selection.size() != items!!.size) {
                //Selected some accounts
                val ids_array = IntArray(tracker!!.selection.size())
                var i = 0
                for (id in tracker!!.selection) {
                    ids_array[i++] = id.toInt()
                }
                viewModel!!.configuration.accounts = ids_array
            } else {
                //Selected all accounts
                viewModel!!.configuration.accounts = null
            }
        }
    }

    private inner class AccountHolder internal constructor(inflater: LayoutInflater, parent: ViewGroup?) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_report_receiver, parent, false)), CompoundButton.OnCheckedChangeListener {
        private val mCheckBox: CheckBox
        private var account: Account? = null
        fun bind(account: Account, isActivated: Boolean) {
            this.account = account
            mCheckBox.text = account.name
            mCheckBox.isChecked = isActivated
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = account!!.id.toLong()
            if (isChecked) tracker!!.select(key) else tracker!!.deselect(key)
            raiseNoneSelected()
        }

        init {
            mCheckBox = itemView.findViewById(R.id.checkBox)
            mCheckBox.setOnCheckedChangeListener(this)
        }
    }

    private inner class AccountAdapter internal constructor() : RecyclerView.Adapter<AccountHolder>() {
        private val accounts: MutableList<Account> = ArrayList()
        private var tracker: SelectionTracker<Long>? = null
        fun setTracker(tracker: SelectionTracker<Long>?) {
            this.tracker = tracker
        }

        override fun getItemCount(): Int {
            return accounts.size
        }

        override fun onBindViewHolder(holder: AccountHolder, position: Int) {
            val account = accounts[position]
            if (tracker != null) {
                holder.bind(account, tracker!!.isSelected(account.id.toLong()))
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AccountHolder {
            val layoutInflater = LayoutInflater.from(context)
            return AccountHolder(layoutInflater, parent)
        }

        fun setItems(accounts: List<Account>) {
            this.accounts.clear()
            this.accounts.addAll(accounts)
            notifyDataSetChanged()
        }

        override fun getItemId(position: Int): Long {
            if (position < 0 || position >= this.itemCount) return -1
            val account = accounts[position]
            return account.id.toLong()
        }

        init {
            setHasStableIds(true)
        }
    }

    companion object {
        fun select(fragmentManager: FragmentManager?): Maybe<Any?> {
            return Maybe.create { s: MaybeEmitter<Any?> ->
                val dialog = AccountsSelectionDialogFragment()
                val args = Bundle()
                dialog.arguments = args
                dialog.mOkListener = View.OnClickListener { v: View? ->
                    dialog.saveState()
                    s.onSuccess(Any())
                }
                dialog.mCancelListener = View.OnClickListener { v: View? -> s.onComplete() }
                dialog.mNoneSelected = object : NoneSelected {
                    override fun noneSelected(none: Boolean) {
                        if (dialog.dialog != null) {
                            val button = (dialog.dialog as AlertDialog?)!!.getButton(AlertDialog.BUTTON_POSITIVE)
                            if (button != null) {
                                button.isEnabled = !none
                            }
                        }
                    }
                }
                dialog.show(fragmentManager!!, AccountsSelectionDialogFragment::class.java.simpleName + Date().time)
            }
        }
    }
}