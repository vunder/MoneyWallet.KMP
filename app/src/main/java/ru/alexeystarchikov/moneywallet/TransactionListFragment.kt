package ru.alexeystarchikov.moneywallet

import android.app.Activity
import android.content.DialogInterface
import android.os.Bundle
import android.view.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.paging.CombinedLoadStates
import androidx.paging.LoadState
import androidx.recyclerview.selection.ItemDetailsLookup
import androidx.recyclerview.selection.ItemKeyProvider
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.selection.SelectionTracker.SelectionPredicate
import androidx.recyclerview.selection.StorageStrategy
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.accounts.IdHolder
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentTransactionListBinding
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment.CategorySelectionDialogListener
import ru.alexeystarchikov.moneywallet.dialogs.ProjectSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.ReceiverSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAllWidgets
import ru.alexeystarchikov.moneywallet.models.*
import ru.alexeystarchikov.moneywallet.recyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue.TRANSACTION_NOTIFICATION_EVENT
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.viewModels.TransactionsListViewModel
import java.util.*
import javax.inject.Inject


class TransactionListFragment : FragmentBase(), OnBackPressed, MenuProvider {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var eventBus: EventBus

    private lateinit var job: Job

    private var mViewModel: TransactionsListViewModel? = null
    private var _binding: FragmentTransactionListBinding? = null
    private val binding get() = _binding!!
    private var snackbar: Snackbar? = null
    private var mReviewType: ReviewType? = null
    private var adapter: TransactionAdapter? = null
    private var optionsMenu: Menu? = null
    private var tracker: SelectionTracker<String>? = null
    private var selectionMode = false
    private var mLastFilterState: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        mViewModel = ViewModelProvider(
            requireActivity(),
            mViewModelFactory
        )[TransactionsListViewModel::class.java]
        mReviewType = ReviewType.values()[arguments?.getInt(ARG_REVIEW_TYPE)
            ?: ReviewType.MonthExpense.ordinal]
        (activity as? SingleFragmentActivity)?.supportActionBar?.title = title
        mLastFilterState = savedInstanceState?.getString("searchState") ?: ""
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("searchState", mLastFilterState)
        super.onSaveInstanceState(outState)
//        mLastFilterState = ""
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionListBinding.inflate(inflater, container, false)

        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) binding.addTransaction.show()
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0 || dy < 0 && _binding?.addTransaction?.isShown == true) binding.addTransaction.hide()
            }
        })

        binding.addTransaction.setOnClickListener {
            val transactionIntent = TransactionActivity.newIntent(requireContext())
            startActivity(transactionIntent)
        }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)

        mViewModel!!.filter().observe(viewLifecycleOwner) { filter: TransactionFilterModeEnum ->
            var query = ""
            if (optionsMenu != null) {
                val item = optionsMenu!!.findItem(R.id.list_transaction_menu_search)
                if (item != null) {
                    val searchView = item.actionView as? SearchView
                    query = searchView?.query?.toString() ?: ""
                }
            }
            updateUI(query, filter)
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_list_transaction, menu)
        optionsMenu = menu
        val menuItem = menu.findItem(R.id.list_transaction_menu_search)
        val searchView = menuItem.actionView as SearchView
        val query = mLastFilterState!!.substring(mLastFilterState!!.indexOf("_") + 1)
        if (mLastFilterState != null && query.isNotBlank()) {
            searchView.isIconified = true
            searchView.onActionViewExpanded()
            searchView.setQuery(query, false)
            searchView.isFocusable = true
            menuItem.expandActionView()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                (menuItem.actionView as? SearchView)?.collectLatestChange { text ->
                    val filterMode = mViewModel!!.filter().value
                    updateUI(text, filterMode ?: TransactionFilterModeEnum.None)
                }
            }
        }
        menu.findItem(R.id.menu_filter_incomes).isVisible = mReviewType === ReviewType.Total
        menu.findItem(R.id.menu_filter_expenses).isVisible = mReviewType === ReviewType.Total
        mViewModel!!.filter().observe(viewLifecycleOwner) { filter: TransactionFilterModeEnum ->
            when (filter) {
                TransactionFilterModeEnum.None -> {
                    optionsMenu!!.findItem(R.id.list_transaction_menu_filter)
                        .setIcon(R.drawable.ic_filter_none_white_24dp)
                    optionsMenu!!.findItem(R.id.menu_filter_none).isChecked = true
                }
                TransactionFilterModeEnum.NotConfirmedOnly -> {
                    optionsMenu!!.findItem(R.id.list_transaction_menu_filter)
                        .setIcon(R.drawable.ic_filter_not_confirmed_white_24dp)
                    optionsMenu!!.findItem(R.id.menu_filter_not_confirmed).isChecked = true
                }
                TransactionFilterModeEnum.ConfirmedOnly -> {
                    optionsMenu!!.findItem(R.id.list_transaction_menu_filter)
                        .setIcon(R.drawable.ic_filter_confirmed_white_24dp)
                    optionsMenu!!.findItem(R.id.menu_filter_confirmed).isChecked = true
                }
                TransactionFilterModeEnum.ExcludeTransfers -> {
                    optionsMenu!!.findItem(R.id.list_transaction_menu_filter)
                        .setIcon(R.drawable.ic_filter_no_transfers_white_24dp)
                    optionsMenu!!.findItem(R.id.menu_filter_no_transfers).isChecked = true
                }
                TransactionFilterModeEnum.TransfersOnly -> {
                    optionsMenu!!.findItem(R.id.list_transaction_menu_filter)
                        .setIcon(R.drawable.ic_filter_transfers_only_white_24dp)
                    optionsMenu!!.findItem(R.id.menu_filter_transfers_only).isChecked = true
                }
                TransactionFilterModeEnum.Incomes -> {
                    optionsMenu!!.findItem(R.id.list_transaction_menu_filter)
                        .setIcon(R.drawable.ic_arrow_income_24dp)
                    optionsMenu!!.findItem(R.id.menu_filter_incomes).isChecked = true
                }
                TransactionFilterModeEnum.Expenses -> {
                    optionsMenu!!.findItem(R.id.list_transaction_menu_filter)
                        .setIcon(R.drawable.ic_arrow_expense_24dp)
                    optionsMenu!!.findItem(R.id.menu_filter_expenses).isChecked = true
                }
            }
        }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.menu_filter_none -> {
                mViewModel!!.setFilter(TransactionFilterModeEnum.None)
                return true
            }
            R.id.menu_filter_not_confirmed -> {
                mViewModel!!.setFilter(TransactionFilterModeEnum.NotConfirmedOnly)
                return true
            }
            R.id.menu_filter_confirmed -> {
                mViewModel!!.setFilter(TransactionFilterModeEnum.ConfirmedOnly)
                return true
            }
            R.id.menu_filter_no_transfers -> {
                mViewModel!!.setFilter(TransactionFilterModeEnum.ExcludeTransfers)
                return true
            }
            R.id.menu_filter_transfers_only -> {
                mViewModel!!.setFilter(TransactionFilterModeEnum.TransfersOnly)
                return true
            }
            R.id.menu_filter_incomes -> {
                mViewModel!!.setFilter(TransactionFilterModeEnum.Incomes)
                return true
            }
            R.id.menu_filter_expenses -> {
                mViewModel!!.setFilter(TransactionFilterModeEnum.Expenses)
                return true
            }
            R.id.delete_transaction -> {
                if (tracker!!.hasSelection() && context != null) {
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.transaction_delete_title)
                        .setMessage(
                            getString(
                                R.string.transaction_delete_several_message,
                                tracker!!.selection.size()
                            )
                        )
                        .setNegativeButton(R.string.dialog_no, null)
                        .setPositiveButton(R.string.budget_delete) { _: DialogInterface?, _: Int ->
                            for (key in tracker!!.selection) {
                                val transaction = mDatabase.transactionDao[key.getId()]
                                transaction?.let { deleteTransaction(it) }
                            }
                            tracker!!.clearSelection()
                            val activity: Activity? = activity
                            if (activity != null) {
                                PreferencesHelper.resetDashboard(activity)
                                updateAllWidgets(activity)
                            }
                        }
                        .show()
                }
                return true
            }
            R.id.confirm_transaction -> {
                if (tracker!!.hasSelection() && context != null) {
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.transaction_confirm_title)
                        .setMessage(
                            getString(
                                R.string.transaction_confirm_several_message,
                                tracker!!.selection.size()
                            )
                        )
                        .setNegativeButton(R.string.dialog_no, null)
                        .setPositiveButton(R.string.transaction_confirm) { _: DialogInterface?, _: Int ->
                            if (adapter!!.itemCount > 0) {
                                val transactionDao = mDatabase.transactionDao
                                for (key in tracker!!.selection) {
                                    val transaction = transactionDao[key.getId()]
                                    transaction?.let { confirmTransaction(it) }
                                }
                            }
                            tracker!!.clearSelection()
                        }
                        .show()
                }
                return true
            }
            R.id.duplicate_transaction -> {
                val transactionIntent =
                    TransactionActivity.newIntent(
                        requireContext(),
                        transactionId = tracker!!.selection.iterator().next().getId(),
                        duplicate = true
                    )
                startActivity(transactionIntent)
                tracker!!.clearSelection()
                return true
            }
            R.id.schedule_transaction -> {
                val transactionIntent =
                    TransactionActivity.newIntent(
                        requireContext(),
                        transactionId = tracker!!.selection.iterator().next().getId(),
                        schedule = true
                    )
                startActivity(transactionIntent)
                tracker!!.clearSelection()
                return true
            }
            R.id.change_receiver -> {
                val activity = activity as AppCompatActivity?
                if (activity != null) {
                    val fragment = ReceiverSelectionDialogFragment.newInstance(emptyGuid(), true)
                    fragment.setOnReceiverSelectionDialogListener { receiver: Receiver ->
                        AlertDialog.Builder(activity)
                            .setTitle(R.string.transactions_change_receiver_title)
                            .setMessage(
                                getString(
                                    R.string.transactions_change_receiver_message,
                                    receiver.name,
                                    tracker!!.selection.size()
                                )
                            )
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setPositiveButton(R.string.transactions_change_receiver) { _: DialogInterface?, _: Int ->
                                val transactionDao = mDatabase.transactionDao
                                for (key in tracker!!.selection) {
                                    val transaction = transactionDao[key.getId()]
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
                    val fragment = CategorySelectionDialogFragment.newInstance(emptyGuid())
                    fragment.setOnCategorySelectionDialogListener(
                        object : CategorySelectionDialogListener {
                            override fun onCategorySelected(category: Category?) {
                                AlertDialog.Builder(requireActivity())
                                    .setTitle(R.string.transactions_change_category_title)
                                    .setMessage(
                                        getString(
                                            R.string.transactions_change_category_message,
                                            category!!.fullName,
                                            tracker!!.selection.size()
                                        )
                                    )
                                    .setNegativeButton(R.string.dialog_cancel, null)
                                    .setPositiveButton(R.string.transactions_change_category) { _: DialogInterface?, _: Int ->
                                        val transactionDao = mDatabase.transactionDao
                                        for (key in tracker!!.selection) {
                                            val transaction = transactionDao[key.getId()]
                                            transaction?.let {
                                                changeCategoryTransaction(
                                                    it,
                                                    category
                                                )
                                            }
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
                    val fragment = ProjectSelectionDialogFragment.newInstance(emptyGuid())
                    fragment.setOnProjectSelectionDialogListener { project: Project ->
                        AlertDialog.Builder(requireActivity())
                            .setTitle(R.string.transactions_change_project_title)
                            .setMessage(
                                getString(
                                    R.string.transactions_change_project_message,
                                    project.fullName,
                                    tracker!!.selection.size()
                                )
                            )
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setPositiveButton(R.string.transactions_change_project) { _: DialogInterface?, _: Int ->
                                val transactionDao = mDatabase.transactionDao
                                for (key in tracker!!.selection) {
                                    val transaction = transactionDao[key.getId()]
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
                    AlertDialog.Builder(requireActivity())
                        .setTitle(R.string.transactions_remove_location_title)
                        .setMessage(
                            getString(
                                R.string.transactions_remove_location_message,
                                tracker!!.selection.size()
                            )
                        )
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .setPositiveButton(R.string.transaction_remove_location) { _: DialogInterface?, _: Int ->
                            for (key in tracker!!.selection) {
                                removeTransactionLocation(key.getId())
                            }
                            tracker!!.clearSelection()
                        }
                        .show()
                }
                return true
            }
        }
        return false
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun updateUI(searchText: String, filter: TransactionFilterModeEnum) {
        val filterState = filter.toString() + "_" + searchText
        if (mLastFilterState == filterState)
            return
        mLastFilterState = filterState
        //Getting list of transactions and initializing RecyclerView
        if (::job.isInitialized)
            job.cancel()
        job = Job()
        if (adapter == null) {
            adapter = TransactionAdapter(
                requireContext(),
                mDatabase,
                mDatabase.transactionDao.getReviewTransactions(mReviewType!!, searchText, filter),
                { id ->
                    if (!selectionMode) {
                        editTransaction(id)
                    }
                }
            ) { id, pos ->
                if (!selectionMode) {
                    selectionMode = true
                    tracker!!.select(createSelectionKey(pos, id))
                }
            }.apply {
                addLoadStateListener(loadStateListener)
            }
            binding.recyclerView.adapter = adapter
        } else {
            adapter?.setDataSourceFactory(
                mDatabase.transactionDao.getReviewTransactions(
                    mReviewType!!,
                    searchText,
                    filter
                )
            )
        }
        viewLifecycleOwner.lifecycleScope.launch(job) {
            adapter!!.transactionsPager.flow
                .onCompletion { adapter?.removeLoadStateListener(loadStateListener) }
                .collectLatest { pagingData ->
                    selectionMode = false
                    updateSelectionMode()
                    adapter!!.submitData(pagingData)
                }
        }
        tracker = SelectionTracker.Builder(
            "mySelection",
            binding.recyclerView,
            object : ItemKeyProvider<String>(SCOPE_MAPPED) {
                override fun getKey(position: Int): String {
                    val viewHolder =
                        binding.recyclerView.findViewHolderForAdapterPosition(position) as IdHolder
                    return createSelectionKey(position, viewHolder.id)
                }

                override fun getPosition(key: String): Int =
                    key.getPosition()
            },
            object : ItemDetailsLookup<String>() {
                override fun getItemDetails(e: MotionEvent): ItemDetails<String>? {
                    val view = binding.recyclerView.findChildViewUnder(e.x, e.y)
                    if (view != null) {
                        val vh = binding.recyclerView.getChildViewHolder(view)
                        if (vh != null) {
                            return object : ItemDetails<String>() {
                                override fun getPosition(): Int {
                                    return vh.bindingAdapterPosition
                                }

                                override fun getSelectionKey(): String {
                                    return createSelectionKey(
                                        vh.bindingAdapterPosition,
                                        (vh as IdHolder).id
                                    )
                                }
                            }
                        }
                    }
                    return null
                }
            },
            StorageStrategy.createStringStorage()
        ).withSelectionPredicate(object : SelectionPredicate<String>() {
            override fun canSetStateForKey(key: String, nextState: Boolean): Boolean {
                return selectionMode
            }

            override fun canSetStateAtPosition(position: Int, nextState: Boolean): Boolean {
                return selectionMode
            }

            override fun canSelectMultiple(): Boolean {
                return true
            }
        }).build()
        tracker!!.addObserver(object : SelectionTracker.SelectionObserver<String>() {
            override fun onItemStateChanged(key: String, selected: Boolean) {
                if (!tracker!!.hasSelection()) {
                    selectionMode = false
                }
                updateSelectionMode()
            }
        })
        adapter!!.setTracker(tracker)
        if (searchText.isNotBlank() || filter.isNotNone) {
            val currency = mDatabase.currencyDao.mainCurrency
            lifecycleScope.launch {
                combine(
                    mDatabase.transactionDao.getReviewSum(mReviewType!!, searchText, filter),
                    mDatabase.transactionDao.getReviewCount(mReviewType!!, searchText, filter)
                ) { amount, count -> Pair(amount, count) }
                    .collectLatest {
                        val text = getString(
                            R.string.transactions_filter_total_sum,
                            currency!!.amountToText(it.first),
                            it.second
                        )
                        if (snackbar == null) {
                            snackbar =
                                Snackbar.make(requireView(), text, Snackbar.LENGTH_INDEFINITE)
                                    .setAction(R.string.transactions_filter_hide_total_sum) {
                                        mViewModel!!.setFilter(TransactionFilterModeEnum.None)
                                        val menuItem =
                                            optionsMenu!!.findItem(R.id.list_transaction_menu_search)
                                        menuItem.collapseActionView()
                                    }
                                    .addCallback(object : Snackbar.Callback() {
                                        private var paddingBottom = 0

                                        override fun onShown(sb: Snackbar) {
                                            if (_binding != null) {
                                                paddingBottom = binding.recyclerView.paddingBottom
                                                val offset = sb.view.height
                                                binding.recyclerView.setPadding(
                                                    binding.recyclerView.paddingLeft,
                                                    binding.recyclerView.paddingTop,
                                                    binding.recyclerView.paddingRight,
                                                    offset
                                                )
                                            }
                                        }

                                        override fun onDismissed(
                                            transientBottomBar: Snackbar,
                                            event: Int
                                        ) {
                                            if (_binding != null) {
                                                binding.recyclerView.setPadding(
                                                    binding.recyclerView.paddingLeft,
                                                    binding.recyclerView.paddingTop,
                                                    binding.recyclerView.paddingRight,
                                                    paddingBottom
                                                )
                                            }
                                        }
                                    })
                        } else {
                            snackbar?.setText(text)
                        }
                        snackbar?.show()
                    }
            }
        } else {
            snackbar?.dismiss()
        }
    }

    override fun onBackPressed(): Boolean {
        if (selectionMode) {
            selectionMode = false
            tracker!!.clearSelection()
            return false
        }
        return true
    }

    private val loadStateListener = { loadState: CombinedLoadStates ->
        _binding?.noTransactions?.visibility =
            if ((loadState.source.refresh is LoadState.NotLoading && loadState.append.endOfPaginationReached && (adapter?.itemCount
                    ?: 0) < 1)
            ) View.VISIBLE else View.GONE
    }

    private val title: String?
        get() = when (mReviewType) {
            ReviewType.DayIncome -> getString(R.string.review_title_day_incomes)
            ReviewType.DayExpense -> getString(R.string.review_title_day_expenses)
            ReviewType.WeekIncome -> getString(R.string.review_title_week_incomes)
            ReviewType.WeekExpense -> getString(R.string.review_title_week_expenses)
            ReviewType.MonthIncome -> getString(R.string.review_title_month_incomes)
            ReviewType.MonthExpense -> getString(R.string.review_title_month_expenses)
            ReviewType.Total -> getString(R.string.review_title_all_transactions)
            else -> null
        }

    private fun editTransaction(id: UUID) {
        val transactionIntent = TransactionActivity.newIntent(requireContext(), id)
        startActivity(transactionIntent)
    }

    private fun deleteTransaction(transaction: Transaction) {
        val oldTransactionNotification = toNotification(mDatabase, transaction)
        eventBus.publish(
            TRANSACTION_NOTIFICATION_EVENT,
            TransactionNotificationPair(oldTransactionNotification, null)
        )
        var account = mDatabase.accountDao[transaction.accountId]
        if (account!!.balance == null) {
            account.balance = mDatabase.accountDao.getBalance(account.id)
        }
        account.balance = account.balance!!.subtract(transaction.amount)
        mDatabase.accountDao.update(account)
        if (transaction.otherTransactionId != null) {
            val otherTransaction = mDatabase.transactionDao[transaction.otherTransactionId!!]
            if (otherTransaction != null) {
                account = mDatabase.accountDao[otherTransaction.accountId]
                if (account!!.balance == null) account.balance =
                    mDatabase.accountDao.getBalance(account.id)
                account.balance = account.balance!!.subtract(otherTransaction.amount)
                mDatabase.accountDao.update(account)
            }
        }
        mDatabase.transactionDao.removeTransaction(transaction)
        eventBus.publish(
            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
            DataChangeNotification("Transaction", transaction)
        )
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
        eventBus.publish(
            TRANSACTION_NOTIFICATION_EVENT,
            TransactionNotificationPair(oldTransactionNotification, newTransactionNotification)
        )
        eventBus.publish(
            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
            DataChangeNotification("Transaction", transaction)
        )
    }

    private fun changeReceiverTransaction(transaction: Transaction, receiver: Receiver) {
        if (transaction.otherTransactionId == null) {
            val oldTransactionNotification = toNotification(mDatabase, transaction)
            transaction.receiverId = receiver.id
            mDatabase.transactionDao.update(transaction)
            val newTransactionNotification = toNotification(mDatabase, transaction)
            eventBus.publish(
                TRANSACTION_NOTIFICATION_EVENT,
                TransactionNotificationPair(oldTransactionNotification, newTransactionNotification)
            )
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("Transaction", transaction)
            )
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
            eventBus.publish(
                TRANSACTION_NOTIFICATION_EVENT,
                TransactionNotificationPair(oldTransactionNotification, newTransactionNotification)
            )
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("Transaction", transaction)
            )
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
            eventBus.publish(
                TRANSACTION_NOTIFICATION_EVENT,
                TransactionNotificationPair(oldTransactionNotification, newTransactionNotification)
            )
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("Transaction", transaction)
            )
        }
    }

    private fun removeTransactionLocation(transactionId: UUID) {
        val dao = mDatabase.transactionDao
        if (dao.hasLocation(transactionId)) {
            val transaction = dao[transactionId]
            val oldTransactionNotification = toNotification(mDatabase, transaction)
            dao.removeLocation(transactionId)
            val newTransactionNotification = toNotification(mDatabase, transaction)
            eventBus.publish(
                TRANSACTION_NOTIFICATION_EVENT,
                TransactionNotificationPair(oldTransactionNotification, newTransactionNotification)
            )
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("TransactionLocation", null)
            )
        }
    }

    private fun updateSelectionMode() {
        (activity as? SingleFragmentActivity)?.supportActionBar?.let { actionBar ->
            actionBar.title =
                if (selectionMode) tracker!!.selection.size().toString() else title
            if (selectionMode) {
                val currency = mDatabase.currencyDao.mainCurrency
                currency?.setPreserveDecimals(
                    PreferencesHelper.getPreserveDecimals(
                        requireContext()
                    )
                )
                val selectedAmount =
                    mDatabase.transactionDao.sumTransactions(tracker!!.selection.map { it.getId() })
                actionBar.subtitle = currency?.amountToText(selectedAmount)
            } else {
                actionBar.subtitle = null
            }
            actionBar.setHomeAsUpIndicator(if (selectionMode) R.drawable.ic_clear_black_24dp else R.drawable.ic_arrow_back_black_24dp)
        }

        optionsMenu?.findItem(R.id.list_transaction_menu_filter)?.isVisible = !selectionMode
        optionsMenu?.findItem(R.id.list_transaction_menu_search)?.isVisible = !selectionMode
        optionsMenu?.findItem(R.id.delete_transaction)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.confirm_transaction)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.duplicate_transaction)?.isVisible =
            tracker?.selection?.size() == 1
        optionsMenu?.findItem(R.id.schedule_transaction)?.isVisible =
            tracker?.selection?.size() == 1
        optionsMenu?.findItem(R.id.change_receiver)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.change_category)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.change_project)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.remove_location)?.isVisible = selectionMode
    }

    companion object {
        private val ARG_REVIEW_TYPE = TransactionListFragment::class.java.name + ".REVIEW_TYPE"
        fun newInstance(reviewType: ReviewType): TransactionListFragment {
            val fragment = TransactionListFragment()
            val args = Bundle()
            args.putInt(ARG_REVIEW_TYPE, reviewType.ordinal)
            fragment.arguments = args
            return fragment
        }
    }
}
