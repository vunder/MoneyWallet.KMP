package ru.alexeystarchikov.moneywallet.Accounts

import android.animation.Animator
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Point
import android.os.Bundle
import android.util.TypedValue
import android.view.*
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContract
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.appcompat.widget.Toolbar
import androidx.fragment.app.Fragment
import androidx.interpolator.view.animation.LinearOutSlowInInterpolator
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.paging.PagedList
import androidx.preference.PreferenceManager
import androidx.recyclerview.selection.ItemDetailsLookup
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.selection.SelectionTracker.SelectionPredicate
import androidx.recyclerview.selection.StorageStrategy
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import butterknife.BindView
import butterknife.ButterKnife
import butterknife.OnClick
import butterknife.Unbinder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.schedulers.Schedulers
import ru.alexeystarchikov.moneywallet.*
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment.AmountDialogListener
import ru.alexeystarchikov.moneywallet.Dialogs.CategorySelectionDialogFragment
import ru.alexeystarchikov.moneywallet.Dialogs.CategorySelectionDialogFragment.CategorySelectionDialogListener
import ru.alexeystarchikov.moneywallet.Dialogs.ProjectSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.Dialogs.ReceiverSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.MyStableIdKeyProvider
import ru.alexeystarchikov.moneywallet.RxExtentions.RxSearchView
import ru.alexeystarchikov.moneywallet.Services.Notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.ViewModels.AccountDetailsViewModel
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.eventbus.EventQueue.TRANSACTION_NOTIFICATION_EVENT
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAllWidgets
import ru.alexeystarchikov.moneywallet.models.*
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlin.math.max

class AccountDetailsFragment : Fragment(), OnBackPressed {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var eventBus: EventBus

    @BindView(R.id.account_details_transaction_recycler_view)
    lateinit var recyclerView: RecyclerView

    @BindView(R.id.account_details_toolbar)
    lateinit var toolbar: Toolbar

    @BindView(R.id.account_details_new_transaction)
    lateinit var fab: FloatingActionButton

    @BindView(R.id.account_details_no_transactions)
    lateinit var noTransactionTextView: TextView
    private var snackbar: Snackbar? = null
    private var adapter: TransactionAdapter? = null
    private var mAccount: Account? = null
    private var mCurrency: Currency? = null
    private val compositeDisposable: CompositeDisposable? = CompositeDisposable()
    private var optionsMenu: Menu? = null
    private lateinit var mViewModel: AccountDetailsViewModel
    private var tracker: SelectionTracker<Long>? = null
    private var selectionMode = false
    private var searchActive = false
    private val transactionEditObserver = registerForActivityResult(TransactionEditContract()) { changed ->
        if (changed) adapter!!.clearBalance()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (activity != null) {
            (requireActivity().application as App).appComponent.inject(this)
            mViewModel = ViewModelProvider(requireActivity(), mViewModelFactory).get(AccountDetailsViewModel::class.java)
            if (arguments != null) {
                val accountId = requireArguments().getInt(ARG_ACCOUNT_ID)
                mViewModel.setAccountId(accountId)
            } else {
                activity?.onBackPressed()
            }
        }
        val activity: Activity? = activity
        if (activity != null) {
            activity.title = null
            if (arguments != null) {
                val accountId = requireArguments().getInt(ARG_ACCOUNT_ID)
                mAccount = mDatabase
                        .accountDao[accountId]
                if (mAccount == null) {
                    mAccount = mDatabase.accountDao.first()
                }
                mCurrency = mDatabase
                        .currencyDao[mAccount!!.currencyId]
                val preserveDecimals = PreferenceManager.getDefaultSharedPreferences(activity).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
                mCurrency!!.setPreserveDecimals(preserveDecimals)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mLastFilterState = ""
    }

    private var mUnbinder: Unbinder? = null

    @BindView(R.id.account_details_name)
    lateinit var accountNameTextView: TextView

    @BindView(R.id.account_details_balance)
    lateinit var balanceTextView: TextView

    @BindView(R.id.account_details_confirmed_balance_layout)
    lateinit var confirmedBalanceLayout: LinearLayout

    @BindView(R.id.account_confirmed_balance)
    lateinit var confirmedBalanceTextView: TextView

    @BindView(R.id.account_details_memo)
    lateinit var memoTextView: TextView

    @BindView(R.id.clayout)
    lateinit var clayout: View

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        setHasOptionsMenu(true)
        val view = inflater.inflate(R.layout.fragment_account_details, container, false)
        mUnbinder = ButterKnife.bind(this, view)
        bindView(view)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        mViewModel.filter().observe(viewLifecycleOwner, { filter: TransactionFilterModeEnum ->
            var query = ""
            if (optionsMenu != null) {
                val item = optionsMenu!!.findItem(R.id.account_details_menu_search)
                if (item != null) {
                    val searchView = item.actionView as SearchView?
                    query = searchView?.query?.toString() ?: ""
                }
            }
            updateUI(query, filter)
        })
    }

    override fun onDestroyView() {
        mUnbinder?.unbind()
        snackbar = null
        super.onDestroyView()
    }

    override fun onDestroy() {
        compositeDisposable?.dispose()
        transactionEditObserver.unregister()

        super.onDestroy()
    }

    @OnClick(R.id.account_details_new_transaction)
    fun newTransactionClick() {
        val transactionIntent = TransactionActivity.newIntentForAccount(context, mAccount!!.id)
        startActivity(transactionIntent)
    }

    private fun bindView(view: View) {
        //Setting toolbar
        val activity = activity as AppCompatActivity?
        activity?.setSupportActionBar(toolbar)
        recyclerView.layoutManager = LinearLayoutManager(activity)
        recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE && ::fab.isInitialized) showFAB(fab)
                super.onScrollStateChanged(recyclerView, newState)
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if ((dy > 0 || dy < 0 && fab.isShown) && ::fab.isInitialized) hideFAB(fab)
            }
        })
        if (mAccount!!.type == AccountType.BankAccount || mAccount!!.type == AccountType.CreditCard || mAccount!!.type == AccountType.DebitCard) {
            confirmedBalanceLayout.visibility = View.VISIBLE
            mDatabase.accountDao.getConfirmedBalance(mAccount!!.id).removeObservers(viewLifecycleOwner)
            mDatabase.accountDao.getConfirmedBalance(mAccount!!.id).observe(
                    viewLifecycleOwner,
                    { confirmedBalance: BigDecimal? -> confirmedBalanceTextView.text = mCurrency!!.amountToText(confirmedBalance) }
            )
        } else {
            confirmedBalanceLayout.visibility = View.GONE
        }
        mDatabase.accountDao.getLive(mAccount!!.id).removeObservers(viewLifecycleOwner)
        mDatabase.accountDao.getLive(mAccount!!.id)
                .observe(viewLifecycleOwner, Observer { account: Account? ->
                    if (account == null) return@Observer
                    mAccount = account
                    adapter!!.setAccount(account)
                    mCurrency = mDatabase.currencyDao[mAccount!!.currencyId]
                    if (context != null) {
                        val preserveDecimals = PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
                        mCurrency!!.setPreserveDecimals(preserveDecimals)
                    }
                    val imageView = view.findViewById<ImageView>(R.id.account_details_image)
                    if (mAccount!!.hasImage() && mAccount!!.image != null) {
                        val bmp = BitmapFactory.decodeByteArray(mAccount!!.image, 0,
                                mAccount!!.image!!.size)
                        imageView.setImageBitmap(bmp)
                    } else {
                        when (mAccount!!.type) {
                            AccountType.BankAccount -> imageView.setImageResource(R.drawable.account_type_bankaccount)
                            AccountType.Cash -> imageView.setImageResource(R.drawable.account_type_cash)
                            AccountType.Credit -> imageView.setImageResource(R.drawable.account_type_bankloan)
                            AccountType.CreditCard, AccountType.DebitCard -> imageView.setImageResource(R.drawable.account_type_card)
                            AccountType.Investments -> imageView.setImageResource(R.drawable.account_type_investments)
                            AccountType.Loan -> imageView.setImageResource(R.drawable.account_type_loan)
                            AccountType.Other -> imageView.setImageResource(R.drawable.account_type_other)
//                            else -> imageView.setImageResource(android.R.color.transparent)
                        }
                    }
                    val searchView = optionsMenu?.findItem(R.id.account_details_menu_search)?.actionView as? SearchView
                    val searchModeActive = searchView?.isIconified == false
                    val display = requireActivity().windowManager.defaultDisplay
                    val size = Point()
                    display.getSize(size)
                    val px = TypedValue.applyDimension(
                            TypedValue.COMPLEX_UNIT_DIP,
                            24 * 4 + 8 * 6 + 24 + 8 + 4 + 44.toFloat(),
                            resources.displayMetrics
                    ).toInt()
                    accountNameTextView.maxWidth = size.x - px
                    accountNameTextView.text = if (searchModeActive) null else mAccount!!.name
                    if (mAccount!!.balance == null) {
                        mAccount!!.balance = mDatabase.accountDao.getBalance(mAccount!!.id)
                    }
                    val balance = mDatabase.accountDao.getBalance(mAccount!!.id)
                    if (mAccount!!.balance == null || mAccount!!.balance!!.compareTo(balance) != 0) {
                        mAccount!!.balance = balance
                        mDatabase.accountDao.update(mAccount)
                        return@Observer
                    }
                    balanceTextView.text = if (searchModeActive) null else balanceText
                    if (account.description != null && account.description!!.trim { it <= ' ' }.isNotEmpty()) {
                        memoTextView.visibility = View.VISIBLE
                        memoTextView.text = account.description!!.trim { it <= ' ' }
                    } else {
                        memoTextView.visibility = View.GONE
                    }
                })
    }

    private var mLastFilterState: String? = null

    private fun updateUI(searchText: String, filter: TransactionFilterModeEnum) {
        val filterState = filter.toString() + "_" + searchText
        if (!StringUtils.textChanged(mLastFilterState, filterState)) {
            return
        }
        mLastFilterState = filterState

        //Getting list of transactions and initializing RecyclerView
        if (adapter != null && adapter!!.transactionsList != null) {
            adapter!!.transactionsList.removeObservers(viewLifecycleOwner)
        }
        adapter = TransactionAdapter(context, mDatabase, searchText, filter,
                { id: Long ->
                    if (!selectionMode) {
                        transactionEditObserver.launch(id.toInt())
                    }
                },
                { id: Long ->
                    if (!selectionMode) {
                        selectionMode = true
                        tracker!!.select(id)
                    }
                },
                mAccount
        )
        adapter!!.transactionsList.observe(viewLifecycleOwner, { pagedList: PagedList<Transaction?>? ->
            selectionMode = false
            updateSelectionMode()
            adapter!!.setPagedList(pagedList)
        })
        recyclerView.adapter = adapter
        tracker = SelectionTracker.Builder(
                "mySelection",
                recyclerView,
                MyStableIdKeyProvider(recyclerView),
                object : ItemDetailsLookup<Long>() {
                    override fun getItemDetails(e: MotionEvent): ItemDetails<Long>? {
                        val view = recyclerView.findChildViewUnder(e.x, e.y)
                        if (view != null) {
                            val vh = recyclerView.getChildViewHolder(view)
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
        ).withSelectionPredicate(object : SelectionPredicate<Long>() {
            override fun canSetStateForKey(key: Long, nextState: Boolean): Boolean {
                return selectionMode
            }

            override fun canSetStateAtPosition(position: Int, nextState: Boolean): Boolean {
                return selectionMode
            }

            override fun canSelectMultiple(): Boolean {
                return true
            }
        }).build()
        tracker!!.addObserver(object : SelectionTracker.SelectionObserver<Long>() {
            override fun onItemStateChanged(key: Long, selected: Boolean) {
                if (!tracker!!.hasSelection()) {
                    selectionMode = false
                }
                updateSelectionMode()
            }
        })
        adapter!!.setTracker(tracker)
        if (!searchText.isBlank() || filter != TransactionFilterModeEnum.None) {
            mDatabase.transactionDao.getSumForAccount(mAccount!!.id, searchText, filter).observe(viewLifecycleOwner, { amount: BigDecimal? ->
                val text = getString(R.string.transactions_filter_total_sum, mCurrency!!.amountToText(amount))
                if (snackbar == null) {
                    snackbar = Snackbar.make(clayout, text, Snackbar.LENGTH_INDEFINITE)
                            .setAction(R.string.transactions_filter_hide_total_sum) {
                                mViewModel.setFilter(TransactionFilterModeEnum.None)
                                val menuItem = optionsMenu?.findItem(R.id.account_details_menu_search)
                                menuItem?.collapseActionView()
                            }
                            .addCallback(object : Snackbar.Callback() {
                                var paddingBottom = 0

                                override fun onShown(sb: Snackbar?) {
                                    if (::recyclerView.isInitialized) {
                                        paddingBottom = recyclerView.paddingBottom
                                        val offset = sb?.view?.height ?: 0
                                        recyclerView.setPadding(recyclerView.paddingLeft, recyclerView.paddingTop, recyclerView.paddingRight, offset)
                                    }
                                }

                                override fun onDismissed(transientBottomBar: Snackbar?, event: Int) {
                                    if (::recyclerView.isInitialized)
                                        recyclerView.setPadding(recyclerView.paddingLeft, recyclerView.paddingTop, recyclerView.paddingRight, paddingBottom)
                                }
                            })
                } else {
                    snackbar?.setText(text)
                }
                snackbar?.show()
            })
        } else {
            snackbar?.dismiss()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_account_details, menu)
        optionsMenu = menu
        val searchView = menu.findItem(R.id.account_details_menu_search).actionView as SearchView
        changeSearchViewTextColor(searchView)
        menu.findItem(R.id.account_details_menu_search).setOnActionExpandListener(object : MenuItem.OnActionExpandListener {
            override fun onMenuItemActionExpand(item: MenuItem): Boolean {
                searchActive = true
                updateSelectionMode()
                return true
            }

            override fun onMenuItemActionCollapse(item: MenuItem): Boolean {
                searchActive = false
                updateSelectionMode()
                return true
            }
        })
        compositeDisposable!!.add(RxSearchView.queryTextChangeEvents(searchView)
                .debounce(Settings.SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        { searchText: String ->
                            val filterMode = mViewModel.filter().value
                            updateUI(searchText, filterMode ?: TransactionFilterModeEnum.None)
                        },
                        { }
                ) {
                    val filterMode = mViewModel.filter().value
                    updateUI("", filterMode ?: TransactionFilterModeEnum.None)
                })
        mViewModel.filter().removeObservers(this)
        mViewModel.filter().observe(this, { filter: TransactionFilterModeEnum? ->
            when (filter) {
                TransactionFilterModeEnum.None -> {
                    optionsMenu!!.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_filter_none_white_24dp)
                    optionsMenu!!.findItem(R.id.menu_filter_none).isChecked = true
                }
                TransactionFilterModeEnum.NotConfirmedOnly -> {
                    optionsMenu!!.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_filter_not_confirmed_white_24dp)
                    optionsMenu!!.findItem(R.id.menu_filter_not_confirmed).isChecked = true
                }
                TransactionFilterModeEnum.ConfirmedOnly -> {
                    optionsMenu!!.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_filter_confirmed_white_24dp)
                    optionsMenu!!.findItem(R.id.menu_filter_confirmed).isChecked = true
                }
                TransactionFilterModeEnum.ExcludeTransfers -> {
                    optionsMenu!!.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_filter_no_transfers_white_24dp)
                    optionsMenu!!.findItem(R.id.menu_filter_no_transfers).isChecked = true
                }
                TransactionFilterModeEnum.Incomes -> {
                    optionsMenu!!.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_arrow_income_24dp)
                    optionsMenu!!.findItem(R.id.menu_filter_incomes).isChecked = true
                }
                TransactionFilterModeEnum.Expenses -> {
                    optionsMenu!!.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_arrow_expense_24dp)
                    optionsMenu!!.findItem(R.id.menu_filter_expenses).isChecked = true
                }
            }
        })
    }

    private fun changeSearchViewTextColor(view: View?) {
        if (view != null) {
            if (view is TextView && context != null) {
                val themeArray = requireContext().theme.obtainStyledAttributes(intArrayOf(android.R.attr.textColorPrimaryInverse))
                try {
                    val index = 0
                    val defaultColourValue = 0
                    val editTextColour = themeArray.getColor(index, defaultColourValue)
                    view.setTextColor(editTextColour)
                } finally {
                    themeArray.recycle()
                }
            } else if (view is ViewGroup) {
                for (i in 0 until view.childCount) {
                    changeSearchViewTextColor(view.getChildAt(i))
                }
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (context != null && activity != null) {
            when (item.itemId) {
                R.id.account_details_match_balance -> {
                    AlertDialog.Builder(context)
                            .setTitle(R.string.account_details_match_balance)
                            .setMessage(R.string.account_details_match_balance_description)
                            .setCancelable(false)
                            .setPositiveButton(R.string.account_details_match_balance) { _: DialogInterface?, _: Int ->
                                //Ask for amount
                                var amount = mDatabase.accountDao.getBalance(mAccount!!.id)
                                amount = amount
                                        .scaleByPowerOfTen(mCurrency!!.digits)
                                amount = amount
                                        .round(MathContext(amount.abs().toInt().toString().length, RoundingMode.HALF_EVEN))
                                        .scaleByPowerOfTen(-mCurrency!!.digits)
                                val amountDialog = AmountDialogFragment.newInstance(amount, mCurrency!!, amount < BigDecimal.ZERO)
                                amountDialog.setAmountDialogListener(object : AmountDialogListener {
                                    override fun onAmountInput(amount: BigDecimal) {
                                        val accountBalance = mDatabase.accountDao.getBalance(mAccount!!.id)
                                        val difference = amount.subtract(accountBalance)
                                        val diff = difference
                                                .scaleByPowerOfTen(mCurrency!!.digits)
                                                .abs()
                                        if (diff > BigDecimal.ONE) {
                                            AlertDialog.Builder(context)
                                                    .setTitle(R.string.account_details_matching_balance)
                                                    .setMessage(String.format(getString(R.string.account_details_matching_balance_create_transaction), mCurrency!!.amountToText(difference), mAccount!!.name, mCurrency!!.amountToText(amount)))
                                                    .setNegativeButton(R.string.dialog_no, null)
                                                    .setPositiveButton(R.string.dialog_yes) { _: DialogInterface?, _: Int ->
                                                        mAccount!!.balance = accountBalance.add(difference)
                                                        mDatabase.accountDao.update(mAccount)
                                                        val transaction = Transaction()
                                                        transaction.amount = difference
                                                        transaction.accountId = mAccount!!.id
                                                        transaction.isConfirmed = true
                                                        transaction.date = Calendar.getInstance(Locale.getDefault()).time
                                                        transaction.memo = getString(R.string.account_details_matching_balance)
                                                        mDatabase.transactionDao.add(transaction)
                                                        updateAllWidgets(activity)
                                                        val newTransactionNotification = toNotification(mDatabase, transaction)
                                                        eventBus.publish(TRANSACTION_NOTIFICATION_EVENT, TransactionNotificationPair(null, newTransactionNotification))
                                                    }
                                                    .setCancelable(false)
                                                    .show()
                                        } else {
                                            AlertDialog.Builder(context)
                                                    .setTitle(R.string.account_details_matching_balance)
                                                    .setMessage(String.format(getString(R.string.account_details_matching_balance_nothing_to_match), mCurrency!!.amountToText(amount), mAccount!!.name, mCurrency!!.amountToText(mAccount!!.balance)))
                                                    .setNeutralButton(R.string.dialog_no, null)
                                                    .setCancelable(false)
                                                    .show()
                                        }
                                    }
                                })
                                amountDialog.show(requireActivity().supportFragmentManager, "InitialBalanceEditDialog")
                            }
                            .setNegativeButton(R.string.dialog_no, null)
                            .show()
                    return true
                }
                R.id.account_details_menu_edit -> {
                    val accountEditIntent = AccountEditActivity.newIntent(context, mAccount!!.id)
                    startActivity(accountEditIntent)
                    return true
                }
                R.id.account_details_menu_delete -> {
                    AlertDialog.Builder(context)
                            .setTitle(R.string.account_delete_title)
                            .setPositiveButton(R.string.account_delete_button_yes) { _: DialogInterface?, _: Int ->
                                val ids = mDatabase.accountDao.getRelatedAccounts(mAccount!!.id)
                                mDatabase.accountDao.remove(mAccount)
                                var i = 0
                                while (i < ids.size) {
                                    val otherAccount = mDatabase.accountDao[ids[i]]
                                    if (otherAccount != null) {
                                        otherAccount.balance = mDatabase.accountDao.getBalance(otherAccount.id)
                                        mDatabase.accountDao.update(otherAccount)
                                    }
                                    ++i
                                }
                                //Clearing "Review" data
                                PreferencesHelper.resetReview(activity)
                                activity?.onBackPressed()
                            }
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setCancelable(true)
                            .setMessage(String.format(getString(R.string.account_delete_message), mAccount!!.name))
                            .show()
                    return true
                }
                R.id.menu_filter_none -> {
                    mViewModel.setFilter(TransactionFilterModeEnum.None)
                    return true
                }
                R.id.menu_filter_not_confirmed -> {
                    mViewModel.setFilter(TransactionFilterModeEnum.NotConfirmedOnly)
                    return true
                }
                R.id.menu_filter_confirmed -> {
                    mViewModel.setFilter(TransactionFilterModeEnum.ConfirmedOnly)
                    return true
                }
                R.id.menu_filter_no_transfers -> {
                    mViewModel.setFilter(TransactionFilterModeEnum.ExcludeTransfers)
                    return true
                }
                R.id.menu_filter_incomes -> {
                    mViewModel.setFilter(TransactionFilterModeEnum.Incomes)
                    return true
                }
                R.id.menu_filter_expenses -> {
                    mViewModel.setFilter(TransactionFilterModeEnum.Expenses)
                    return true
                }
                R.id.delete_transaction -> {
                    if (tracker!!.hasSelection() && context != null) {
                        AlertDialog.Builder(context)
                                .setTitle(R.string.transaction_delete_title)
                                .setMessage(getString(R.string.transaction_delete_several_message, tracker!!.selection.size()))
                                .setNegativeButton(R.string.dialog_no, null)
                                .setPositiveButton(R.string.budget_delete) { _: DialogInterface?, _: Int ->
                                    var maxPosition = -1
                                    for (id in tracker!!.selection) {
                                        val transaction = mDatabase.transactionDao[id.toInt()]
                                        if (transaction != null) { //Could be null since deleting transfers delete both transactions
                                            maxPosition = max(maxPosition, deleteTransaction(transaction))
                                        }
                                    }
                                    adapter!!.waitForList(maxPosition - tracker!!.selection.size() + 1)
                                    tracker!!.clearSelection()
                                    val activity: Activity? = activity
                                    if (activity != null) {
                                        PreferencesHelper.resetReview(activity)
                                        updateAllWidgets(activity)
                                    }
                                }
                                .show()
                    }
                    return true
                }
                R.id.confirm_transaction -> {
                    if (tracker!!.hasSelection() && context != null) {
                        AlertDialog.Builder(context)
                                .setTitle(R.string.transaction_confirm_title)
                                .setMessage(getString(R.string.transaction_confirm_several_message, tracker!!.selection.size()))
                                .setNegativeButton(R.string.dialog_no, null)
                                .setPositiveButton(R.string.transaction_confirm) { _: DialogInterface?, _: Int ->
                                    val transactionDao = mDatabase.transactionDao
                                    for (id in tracker!!.selection) {
                                        val transaction = transactionDao[id.toInt()]
                                        transaction?.let { confirmTransaction(it) }
                                    }
                                    tracker!!.clearSelection()
                                }
                                .show()
                    }
                    return true
                }
                R.id.duplicate_transaction -> {
                    if (!tracker!!.selection.isEmpty) {
                        val transactionIntent = TransactionActivity.newIntent(context, tracker!!.selection.iterator().next().toInt(), true)
                        startActivity(transactionIntent)
                        tracker!!.clearSelection()
                    }
                    return true
                }
                R.id.change_receiver -> {
                    val activity = activity as AppCompatActivity?
                    if (activity != null) {
                        val fragment = ReceiverSelectionDialogFragment.newInstance(0, true)
                        fragment.setOnReceiverSelectionDialogListener { receiver: Receiver ->
                            AlertDialog.Builder(activity)
                                    .setTitle(R.string.transactions_change_receiver_title)
                                    .setMessage(getString(R.string.transactions_change_receiver_message, receiver.name, tracker!!.selection.size()))
                                    .setNegativeButton(R.string.dialog_cancel, null)
                                    .setPositiveButton(R.string.transactions_change_receiver) { _: DialogInterface?, _: Int ->
                                        val transactionDao = mDatabase.transactionDao
                                        for (id in tracker!!.selection) {
                                            val transaction = transactionDao[id.toInt()]
                                            transaction?.let { changeReceiverTransaction(it, receiver) }
                                        }
                                        tracker!!.clearSelection()
                                    }
                                    .show()
                        }
                        fragment.show(activity.supportFragmentManager, "ChangeReceiver")
                    }
                    return true
                }
                R.id.change_category -> {
                    if (activity != null) {
                        val fragment = CategorySelectionDialogFragment.newInstance(0)
                        fragment.setOnCategorySelectionDialogListener(
                                object : CategorySelectionDialogListener {
                                    override fun onCategorySelected(category: Category?) {
                                        AlertDialog.Builder(activity)
                                                .setTitle(R.string.transactions_change_category_title)
                                                .setMessage(getString(R.string.transactions_change_category_message, category!!.fullName, tracker!!.selection.size()))
                                                .setNegativeButton(R.string.dialog_cancel, null)
                                                .setPositiveButton(R.string.transactions_change_category) { _: DialogInterface?, _: Int ->
                                                    val transactionDao = mDatabase.transactionDao
                                                    for (id in tracker!!.selection) {
                                                        val transaction = transactionDao[id.toInt()]
                                                        transaction?.let { changeCategoryTransaction(it, category) }
                                                    }
                                                    tracker!!.clearSelection()
                                                }
                                                .show()
                                    }

                                    override fun onAccountSelected(account: Account?) {}
                                }
                        )
                        fragment.show(requireActivity().supportFragmentManager, "ChangeCategory")
                    }
                    return true
                }
                R.id.change_project -> {
                    if (activity != null) {
                        val fragment = ProjectSelectionDialogFragment.newInstance(0)
                        fragment.setOnProjectSelectionDialogListener { project: Project ->
                            AlertDialog.Builder(activity)
                                    .setTitle(R.string.transactions_change_project_title)
                                    .setMessage(getString(R.string.transactions_change_project_message, project.fullName, tracker!!.selection.size()))
                                    .setNegativeButton(R.string.dialog_cancel, null)
                                    .setPositiveButton(R.string.transactions_change_project) { _: DialogInterface?, _: Int ->
                                        val transactionDao = mDatabase.transactionDao
                                        for (id in tracker!!.selection) {
                                            val transaction = transactionDao[id.toInt()]
                                            transaction?.let { changeProjectTransaction(it, project) }
                                        }
                                        tracker!!.clearSelection()
                                    }
                                    .show()
                        }
                        fragment.show(requireActivity().supportFragmentManager, "ChangeProject")
                    }
                    return true
                }
                R.id.remove_location -> {
                    if (activity != null) {
                        AlertDialog.Builder(activity)
                                .setTitle(R.string.transactions_remove_location_title)
                                .setMessage(getString(R.string.transactions_remove_location_message, tracker!!.selection.size()))
                                .setNegativeButton(R.string.dialog_cancel, null)
                                .setPositiveButton(R.string.transaction_remove_location) { _: DialogInterface?, _: Int ->
                                    for (id in tracker!!.selection) {
                                        removeTransactionLocation(id.toInt())
                                    }
                                    tracker!!.clearSelection()
                                }
                                .show()
                    }
                    return true
                }
            }
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onBackPressed(): Boolean {
        if (selectionMode) {
            selectionMode = false
            tracker!!.clearSelection()
            return false
        }
        return true
    }

    private fun deleteTransaction(transaction: Transaction): Int {
        val transactionDao = mDatabase.transactionDao
        val oldTransactionNotification = toNotification(mDatabase, transaction)
        eventBus.publish(TRANSACTION_NOTIFICATION_EVENT, TransactionNotificationPair(oldTransactionNotification, null))
        var account = mDatabase.accountDao[transaction.accountId]
        var balance = mDatabase.accountDao.getBalance(transaction.accountId).subtract(transaction.amount)
        account!!.balance = balance
        mDatabase.accountDao.update(account)
        if (transaction.otherTransactionId != null) {
            var otherTransaction = transactionDao[transaction.otherTransactionId!!]
            if (otherTransaction == null) {
                //Creating stub object
                otherTransaction = Transaction()
                otherTransaction.accountId = mDatabase.accountDao.all()[0].id
                otherTransaction.amount = transaction.amount.negate()
            }
            account = mDatabase.accountDao[otherTransaction.accountId]
            balance = mDatabase.accountDao.getBalance(otherTransaction.accountId).subtract(otherTransaction.amount)
            account!!.balance = balance
            mDatabase.accountDao.update(account)
        }
        transactionDao.removeTransaction(transaction)
        return adapter!!.itemDeleted(transaction)
    }

    private fun confirmTransaction(transaction: Transaction) {
        val transactionDao = mDatabase.transactionDao
        val oldTransactionNotification = toNotification(mDatabase, transaction)
        transaction.isConfirmed = true
        transactionDao.update(transaction)
        if (transaction.otherTransactionId != null) {
            val otherTransaction = transactionDao[transaction.otherTransactionId!!]
            if (otherTransaction != null) {
                otherTransaction.isConfirmed = true
                transactionDao.update(otherTransaction)
            }
        }
        val newTransactionNotification = toNotification(mDatabase, transaction)
        eventBus.publish(TRANSACTION_NOTIFICATION_EVENT, TransactionNotificationPair(oldTransactionNotification, newTransactionNotification))
    }

    private fun changeReceiverTransaction(transaction: Transaction, receiver: Receiver) {
        if (transaction.otherTransactionId == null) {
            val oldTransactionNotification = toNotification(mDatabase, transaction)
            transaction.receiverId = receiver.id
            mDatabase.transactionDao.update(transaction)
            val newTransactionNotification = toNotification(mDatabase, transaction)
            eventBus.publish(TRANSACTION_NOTIFICATION_EVENT, TransactionNotificationPair(oldTransactionNotification, newTransactionNotification))
        }
    }

    private fun changeCategoryTransaction(transaction: Transaction, category: Category?) {
        if (transaction.otherTransactionId == null) {
            val oldTransactionNotification = toNotification(mDatabase, transaction)
            val dao = mDatabase.transactionDao
            if (dao.hasSplits(transaction.id)) {
                //Updating split's project
                for (split in dao.getSplits(transaction.id)) {
                    split.categoryId = category!!.id
                    dao.update(split)
                }
            } else {
                transaction.categoryId = category!!.id
                dao.update(transaction)
            }
            val newTransactionNotification = toNotification(mDatabase, transaction)
            eventBus.publish(TRANSACTION_NOTIFICATION_EVENT, TransactionNotificationPair(oldTransactionNotification, newTransactionNotification))
        }
    }

    private fun changeProjectTransaction(transaction: Transaction, project: Project) {
        if (transaction.otherTransactionId == null) {
            val oldTransactionNotification = toNotification(mDatabase, transaction)
            val dao = mDatabase.transactionDao
            if (dao.hasSplits(transaction.id)) {
                //Updating split's project
                for (split in dao.getSplits(transaction.id)) {
                    split.projectId = project.id
                    dao.update(split)
                }
            } else {
                transaction.projectId = project.id
                dao.update(transaction)
            }
            val newTransactionNotification = toNotification(mDatabase, transaction)
            eventBus.publish(TRANSACTION_NOTIFICATION_EVENT, TransactionNotificationPair(oldTransactionNotification, newTransactionNotification))
        }
    }

    private fun removeTransactionLocation(transactionId: Int) {
        val dao = mDatabase.transactionDao
        if (dao.hasLocation(transactionId)) {
            val transaction = dao[transactionId]
            val oldTransactionNotification = toNotification(mDatabase, transaction)
            dao.removeLocation(transactionId)
            if (transaction!!.otherTransactionId != null) {
                dao.removeLocation(transaction.otherTransactionId!!)
            }
            val newTransactionNotification = toNotification(mDatabase, transaction)
            eventBus.publish(TRANSACTION_NOTIFICATION_EVENT, TransactionNotificationPair(oldTransactionNotification, newTransactionNotification))
        }
    }

    private fun updateSelectionMode() {
        if (searchActive) accountNameTextView.text = null else accountNameTextView.text = if (selectionMode) tracker!!.selection.size().toString() else mAccount!!.name
        if (searchActive) balanceTextView.text = null else balanceTextView.text = if (selectionMode) mCurrency!!.amountToText(mDatabase.transactionDao.sumTransactionsForAccount(tracker!!.selection)) else balanceText
        toolbar.setNavigationIcon(if (selectionMode) R.drawable.ic_clear_white_24dp else R.drawable.ic_arrow_back_white_24dp)
        if (optionsMenu != null) {
            optionsMenu!!.findItem(R.id.list_transaction_menu_filter).isVisible = !selectionMode
            optionsMenu!!.findItem(R.id.account_details_menu_search).isVisible = !selectionMode
            optionsMenu!!.findItem(R.id.account_details_match_balance).isVisible = !selectionMode
            optionsMenu!!.findItem(R.id.account_details_menu_edit).isVisible = !selectionMode
            optionsMenu!!.findItem(R.id.account_details_menu_delete).isVisible = !selectionMode
            optionsMenu!!.findItem(R.id.delete_transaction).isVisible = selectionMode
            optionsMenu!!.findItem(R.id.confirm_transaction).isVisible = selectionMode
            optionsMenu!!.findItem(R.id.duplicate_transaction).isVisible = tracker!!.selection.size() == 1
            optionsMenu!!.findItem(R.id.change_receiver).isVisible = selectionMode
            optionsMenu!!.findItem(R.id.change_category).isVisible = selectionMode
            optionsMenu!!.findItem(R.id.change_project).isVisible = selectionMode
            optionsMenu!!.findItem(R.id.remove_location).isVisible = selectionMode
        }
    }

    private fun showFAB(fab: FloatingActionButton?) {
        if (fab!!.tag != null) {
            fab.animate().cancel() //cancel all animations
            fab.scaleX = 0f
            fab.scaleY = 0f
            fab.alpha = 0f
            (fab as View?)!!.visibility = View.VISIBLE
            //values from support lib source code
            fab.animate().setDuration(200).scaleX(1f).scaleY(1f).alpha(1f)
                    .setInterpolator(LinearOutSlowInInterpolator())
                    .setListener(object : Animator.AnimatorListener {
                        override fun onAnimationStart(animation: Animator) {}
                        override fun onAnimationEnd(animation: Animator) {
                            fab.tag = null
                        }

                        override fun onAnimationCancel(animation: Animator) {}
                        override fun onAnimationRepeat(animation: Animator) {}
                    })
        }
    }

    private fun hideFAB(fab: FloatingActionButton?) {
        if (fab!!.tag == null) {
            fab.tag = fab
            fab.animate().cancel() //cancel all animations
            fab.scaleX = 1f
            fab.scaleY = 1f
            fab.alpha = 1f
            //values from support lib source code
            fab.animate().setDuration(200).scaleX(0f).scaleY(0f).alpha(0f)
                    .setInterpolator(LinearOutSlowInInterpolator())
                    .setListener(object : Animator.AnimatorListener {
                        override fun onAnimationStart(animation: Animator) {}
                        override fun onAnimationEnd(animation: Animator) {
                            (fab as View?)!!.visibility = View.INVISIBLE
                        }

                        override fun onAnimationCancel(animation: Animator) {}
                        override fun onAnimationRepeat(animation: Animator) {}
                    })
        }
    }

    private val balanceText: String
        get() {
            var amountText: String
            var balance = mAccount!!.balance
            if (balance == null) balance = BigDecimal.ZERO
            if (mAccount!!.type == AccountType.Loan) {
                amountText = mCurrency!!.amountToText(balance!!.abs())
                amountText = when {
                    balance > BigDecimal.ZERO -> {
                        getString(R.string.account_loan_owes_you) + " " + amountText
                    }
                    balance < BigDecimal.ZERO -> {
                        getString(R.string.account_loan_you_owe) + " " + amountText
                    }
                    else -> {
                        getString(R.string.dialog_ok)
                    }
                }
            } else {
                amountText = mCurrency!!.amountToText(balance)
            }
            return amountText
        }

    internal class TransactionEditContract : ActivityResultContract<Int?, Boolean>() {
        override fun createIntent(context: Context, input: Int?): Intent {
            return TransactionActivity.newIntent(context, input!!)
        }

        override fun parseResult(resultCode: Int, intent: Intent?): Boolean {
            return intent != null && intent.getBooleanExtra("Changed", false)
        }
    }

    companion object {
        private const val ARG_ACCOUNT_ID = "ACCOUNT_ID"
        fun newInstance(accountId: Int): AccountDetailsFragment {
            val fragment = AccountDetailsFragment()
            val args = Bundle()
            args.putInt(ARG_ACCOUNT_ID, accountId)
            fragment.arguments = args
            return fragment
        }
    }
}