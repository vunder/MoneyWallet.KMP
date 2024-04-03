package ru.alexeystarchikov.moneywallet

import android.content.DialogInterface
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.core.view.MenuProvider
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.paging.CombinedLoadStates
import androidx.paging.LoadState
import androidx.recyclerview.selection.ItemDetailsLookup
import androidx.recyclerview.selection.ItemKeyProvider
import androidx.recyclerview.selection.SelectionPredicates
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.selection.StorageStrategy
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.accounts.IdHolder
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentTransactionListBinding
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment.CategorySelectionDialogListener
import ru.alexeystarchikov.moneywallet.dialogs.ProjectSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.ReceiverSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAllWidgets
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.helpers.createSelectionKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getId
import ru.alexeystarchikov.moneywallet.helpers.getPosition
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.recyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.viewModels.TransactionsListViewModel
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import javax.inject.Inject


@AndroidEntryPoint
class TransactionListFragment : FragmentBase(), MenuProvider {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    private val mViewModel: TransactionsListViewModel by activityViewModels()
    private var _binding: FragmentTransactionListBinding? = null
    private val binding get() = _binding!!
    private var snackbar: Snackbar? = null
    private lateinit var adapter: TransactionAdapter
    private var optionsMenu: Menu? = null
    private lateinit var tracker: SelectionTracker<String>

    private val sdf = SimpleDateFormat("LLLL yy", Locale.getDefault())
    private var transactionsDate: String = ""
    private var transactionsDateToast: Toast? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val reviewType = ReviewType.entries[arguments?.getInt(ARG_REVIEW_TYPE)
            ?: ReviewType.MonthExpense.ordinal]
        mViewModel.setReviewType(reviewType)
        (activity as? SingleFragmentActivity)?.supportActionBar?.title = getTitle(reviewType)

        requireActivity().onBackPressedDispatcher.addCallback(this, onBackPressedCallback)

        adapter = TransactionAdapter(
            requireContext(),
            mDatabase,
            {
                if (!tracker.hasSelection()) {
                    editTransaction(it)
                }
            }
        ) { id, pos ->
            if (!tracker.hasSelection()) {
                tracker.select(createSelectionKey(pos, id))
            }
        }.apply {
            addLoadStateListener(loadStateListener)
        }
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (::tracker.isInitialized && tracker.hasSelection()) {
                tracker.clearSelection()
            } else if (mViewModel.hasAnyFilter()) {
                mViewModel.resetFilters()
            } else {
                this.remove()
                activity?.onBackPressedDispatcher?.onBackPressed()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        if (::tracker.isInitialized)
            tracker.onSaveInstanceState(outState)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionListBinding.inflate(inflater, container, false)

        binding.recyclerView.adapter = adapter
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) _binding?.addTransaction?.show()

                // Show toast with month of the top most transaction
                val position =
                    (recyclerView.layoutManager as LinearLayoutManager).findFirstVisibleItemPosition()
                if (position >= 0)
                    adapter.getItemAtPosition(position)?.let {
                        val newDate = sdf.format(it.date)
                        if (transactionsDate != newDate) {// || toast == null) {
                            Log.d("transactions", "newDate=$newDate")
                            transactionsDate = newDate
                            transactionsDateToast?.cancel()
                            transactionsDateToast = Toast.makeText(
                                requireContext(),
                                transactionsDate,
                                Toast.LENGTH_LONG
                            )
                            transactionsDateToast?.show()
                        }
                    }
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0 || dy < 0 && _binding?.addTransaction?.isShown == true) binding.addTransaction.hide()
            }
        })

        binding.addTransaction.setOnClickListener {
            if (!mDatabase.accountDao.hasItems()) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.transaction_create_title)
                    .setMessage(R.string.transaction_cannot_create_without_accounts)
                    .setPositiveButton(R.string.dialog_ok, null)
                    .show()
                return@setOnClickListener
            }
            val transactionIntent = TransactionActivity.newIntent(requireContext())
            startActivity(transactionIntent)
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
                                override fun getPosition(): Int = vh.bindingAdapterPosition

                                override fun getSelectionKey(): String = createSelectionKey(
                                    vh.bindingAdapterPosition,
                                    (vh as IdHolder).id
                                )
                            }
                        }
                    }
                    return null
                }
            },
            StorageStrategy.createStringStorage()
        ).withSelectionPredicate(SelectionPredicates.createSelectAnything()).build()
        tracker.onRestoreInstanceState(savedInstanceState)
        tracker.addObserver(object : SelectionTracker.SelectionObserver<String>() {
            override fun onItemStateChanged(key: String, selected: Boolean) {
                updateSelectionMode()
            }
        })
        adapter.setTracker(tracker)

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)

        viewLifecycleOwner.lifecycleScope.launch {
//                launch {
//                    mViewModel.searchPattern.collect {
//                        val searchView = optionsMenu?.findItem(R.id.list_transaction_menu_search)?.actionView as? SearchView
//                        searchView?.setQuery(it, false)
//                    }
//                }
            launch {
                mViewModel.getFilterPanelTextOld().collect { (amountText, count) ->
                    val text = getString(
                        R.string.transactions_filter_total_sum,
                        amountText,
                        count
                    )
                    if (snackbar == null) {
                        snackbar = createSnackBar(text)
                    } else {
                        snackbar?.setText(text)
                    }
                    snackbar?.show()
                }
            }
            launch {
                // Hiding filter panel if no filter
                mViewModel.hasAnyFiltering
                    .onEach {
                        // Clearing current selection
                        if (!tracker.clearSelection())
                        // If nothing to clear - just refresh UI state
                        // Otherwise UI update will be triggered by selection change
                            updateSelectionMode()
                    }
                    .collect {
                        if (!it)
                            snackbar?.dismiss()
                    }
            }
        }
        CoroutineScope(Dispatchers.IO).launch {
            mViewModel.getTransactionsOld()
                .onCompletion { adapter.removeLoadStateListener(loadStateListener) }
                .collectLatest {
                    adapter.submitData(it)
                    adapter.getItemAtPosition(0)?.let { transaction ->
                        transactionsDate = sdf.format(transaction.date)
                    } ?: run {
                        transactionsDate = ""
                    }
                }
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_list_transaction, menu)
        optionsMenu = menu
        val menuItem = menu.findItem(R.id.list_transaction_menu_search)
        val searchView = menuItem.actionView as SearchView
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                searchView.collectLatestChange {
                    mViewModel.setSearchPattern(it)
                }
            }
        }
        if (mViewModel.hasSearchPattern()) {
            searchView.isIconified = true
            searchView.onActionViewExpanded()
            searchView.setQuery(mViewModel.getSearchPattern(), false)
            searchView.isFocusable = true
            menuItem.expandActionView()
        }

        lifecycleScope.launch {
            // Show income/expense filters in total only
            // They do not need in other sections
            val reviewType = mViewModel.reviewType.first()
            menu.findItem(R.id.menu_filter_incomes).isVisible = reviewType == ReviewType.Total
            menu.findItem(R.id.menu_filter_expenses).isVisible = reviewType == ReviewType.Total
        }
        lifecycleScope.launch {
            mViewModel.filter.collect {
                when (it) {
                    TransactionFilterModeEnum.None -> {
                        optionsMenu?.findItem(R.id.list_transaction_menu_filter)
                            ?.setIcon(R.drawable.ic_filter_none_black_24dp)
                        optionsMenu?.findItem(R.id.menu_filter_none)?.isChecked = true
                    }

                    TransactionFilterModeEnum.NotConfirmedOnly -> {
                        optionsMenu?.findItem(R.id.list_transaction_menu_filter)
                            ?.setIcon(R.drawable.ic_filter_not_confirmed_black_24dp)
                        optionsMenu?.findItem(R.id.menu_filter_not_confirmed)?.isChecked = true
                    }

                    TransactionFilterModeEnum.ConfirmedOnly -> {
                        optionsMenu?.findItem(R.id.list_transaction_menu_filter)
                            ?.setIcon(R.drawable.ic_filter_confirmed_black_24dp)
                        optionsMenu?.findItem(R.id.menu_filter_confirmed)?.isChecked = true
                    }

                    TransactionFilterModeEnum.ExcludeTransfers -> {
                        optionsMenu?.findItem(R.id.list_transaction_menu_filter)
                            ?.setIcon(R.drawable.ic_filter_no_transfers_black_24dp)
                        optionsMenu?.findItem(R.id.menu_filter_no_transfers)?.isChecked = true
                    }

                    TransactionFilterModeEnum.TransfersOnly -> {
                        optionsMenu?.findItem(R.id.list_transaction_menu_filter)
                            ?.setIcon(R.drawable.ic_filter_transfers_only_black_24dp)
                        optionsMenu?.findItem(R.id.menu_filter_transfers_only)?.isChecked = true
                    }

                    TransactionFilterModeEnum.Incomes -> {
                        optionsMenu?.findItem(R.id.list_transaction_menu_filter)
                            ?.setIcon(R.drawable.ic_arrow_income_24dp)
                        optionsMenu?.findItem(R.id.menu_filter_incomes)?.isChecked = true
                    }

                    TransactionFilterModeEnum.Expenses -> {
                        optionsMenu?.findItem(R.id.list_transaction_menu_filter)
                            ?.setIcon(R.drawable.ic_arrow_expense_24dp)
                        optionsMenu?.findItem(R.id.menu_filter_expenses)?.isChecked = true
                    }
                }
            }
        }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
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

            R.id.menu_filter_transfers_only -> {
                mViewModel.setFilter(TransactionFilterModeEnum.TransfersOnly)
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
                if (tracker.hasSelection() && context != null) {
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.transaction_delete_title)
                        .setMessage(
                            getString(
                                R.string.transaction_delete_several_message,
                                tracker.selection.size()
                            )
                        )
                        .setNegativeButton(R.string.dialog_no, null)
                        .setPositiveButton(R.string.budget_delete) { _: DialogInterface?, _: Int ->
                            for (key in tracker.selection) {
                                val transaction = mDatabase.transactionDao[key.getId()]
                                transaction?.let { deleteTransaction(it) }
                            }
                            tracker.clearSelection()
                            activity?.let { updateAllWidgets(it) }
                        }
                        .show()
                }
                return true
            }

            R.id.confirm_transaction -> {
                if (tracker.hasSelection() && context != null) {
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.transaction_confirm_title)
                        .setMessage(
                            getString(
                                R.string.transaction_confirm_several_message,
                                tracker.selection.size()
                            )
                        )
                        .setNegativeButton(R.string.dialog_no, null)
                        .setPositiveButton(R.string.transaction_confirm) { _: DialogInterface?, _: Int ->
                            if (adapter.itemCount > 0) {
                                val transactionDao = mDatabase.transactionDao
                                for (key in tracker.selection) {
                                    val transaction = transactionDao[key.getId()]
                                    transaction?.let { confirmTransaction(it) }
                                }
                            }
                            tracker.clearSelection()
                        }
                        .show()
                }
                return true
            }

            R.id.duplicate_transaction -> {
                val transactionIntent =
                    TransactionActivity.newIntent(
                        requireContext(),
                        transactionId = tracker.selection.iterator().next().getId(),
                        duplicate = true
                    )
                startActivity(transactionIntent)
                tracker.clearSelection()
                return true
            }

            R.id.schedule_transaction -> {
                val transactionIntent =
                    TransactionActivity.newIntent(
                        requireContext(),
                        transactionId = tracker.selection.iterator().next().getId(),
                        schedule = true
                    )
                startActivity(transactionIntent)
                tracker.clearSelection()
                return true
            }

            R.id.change_receiver -> {
                val fragment = ReceiverSelectionDialogFragment.newInstance(emptyGuid(), true)
                fragment.setOnReceiverSelectionDialogListener { receiver: Receiver ->
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.transactions_change_receiver_title)
                        .setMessage(
                            getString(
                                R.string.transactions_change_receiver_message,
                                receiver.name,
                                tracker.selection.size()
                            )
                        )
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .setPositiveButton(R.string.transactions_change_receiver) { _: DialogInterface?, _: Int ->
                            val transactionDao = mDatabase.transactionDao
                            for (key in tracker.selection) {
                                transactionDao[key.getId()]?.let { transaction ->
                                    changeReceiverTransaction(transaction, receiver)
                                    transaction.otherTransactionId?.let {
                                        transactionDao[it]?.let { otherTransaction ->
                                            changeReceiverTransaction(otherTransaction, receiver)
                                        }
                                    }
                                }
                            }
                            tracker.clearSelection()
                        }
                        .show()
                }
                fragment.show(requireActivity().supportFragmentManager, "ChangeReceiver")

                return true
            }

            R.id.change_category -> {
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
                                        tracker.selection.size()
                                    )
                                )
                                .setNegativeButton(R.string.dialog_cancel, null)
                                .setPositiveButton(R.string.transactions_change_category) { _: DialogInterface?, _: Int ->
                                    val transactionDao = mDatabase.transactionDao
                                    for (key in tracker.selection) {
                                        transactionDao[key.getId()]?.let { transaction ->
                                            changeCategoryTransaction(transaction, category)
                                            transaction.otherTransactionId?.let {
                                                transactionDao[it]?.let { otherTransaction ->
                                                    changeCategoryTransaction(otherTransaction, category)
                                                }
                                            }
                                        }
                                    }
                                    tracker.clearSelection()
                                }
                                .show()
                        }

                        override fun onAccountSelected(account: Account?) {}
                    }
                )
                fragment.show(requireActivity().supportFragmentManager, "ChangeCategory")

                return true
            }

            R.id.change_project -> {
                val fragment = ProjectSelectionDialogFragment.newInstance(emptyGuid())
                fragment.setOnProjectSelectionDialogListener { project: Project ->
                    AlertDialog.Builder(requireActivity())
                        .setTitle(R.string.transactions_change_project_title)
                        .setMessage(
                            getString(
                                R.string.transactions_change_project_message,
                                project.fullName,
                                tracker.selection.size()
                            )
                        )
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .setPositiveButton(R.string.transactions_change_project) { _: DialogInterface?, _: Int ->
                            val transactionDao = mDatabase.transactionDao
                            for (key in tracker.selection) {
                                transactionDao[key.getId()]?.let { transaction ->
                                    changeProjectTransaction(transaction, project)
                                    transaction.otherTransactionId?.let {
                                        transactionDao[it]?.let { otherTransaction ->
                                            changeProjectTransaction(otherTransaction, project)
                                        }
                                    }
                                }
                            }
                            tracker.clearSelection()
                        }
                        .show()
                }
                fragment.show(requireActivity().supportFragmentManager, "ChangeProject")

                return true
            }

            R.id.remove_location -> {
                AlertDialog.Builder(requireActivity())
                    .setTitle(R.string.transactions_remove_location_title)
                    .setMessage(
                        getString(
                            R.string.transactions_remove_location_message,
                            tracker.selection.size()
                        )
                    )
                    .setNegativeButton(R.string.dialog_cancel, null)
                    .setPositiveButton(R.string.transaction_remove_location) { _: DialogInterface?, _: Int ->
                        for (key in tracker.selection) {
                            removeTransactionLocation(key.getId())
                        }
                        tracker.clearSelection()
                    }
                    .show()

                return true
            }
        }
        return false
    }

    override fun onDestroyView() {
        super.onDestroyView()
        snackbar = null
        _binding = null
    }

    private val loadStateListener = { loadState: CombinedLoadStates ->
        _binding?.noTransactions?.visibility =
            if ((loadState.source.refresh is LoadState.NotLoading && loadState.append.endOfPaginationReached && adapter.itemCount < 1))
                View.VISIBLE
            else
                View.GONE
    }

    private fun getTitle(reviewType: ReviewType): String =
        when (reviewType) {
            ReviewType.DayIncome -> getString(R.string.review_title_day_incomes)
            ReviewType.DayExpense -> getString(R.string.review_title_day_expenses)
            ReviewType.WeekIncome -> getString(R.string.review_title_week_incomes)
            ReviewType.WeekExpense -> getString(R.string.review_title_week_expenses)
            ReviewType.MonthIncome -> getString(R.string.review_title_month_incomes)
            ReviewType.MonthExpense -> getString(R.string.review_title_month_expenses)
            ReviewType.YearIncome -> getString(R.string.review_title_year_incomes)
            ReviewType.YearExpense -> getString(R.string.review_title_year_expenses)
            ReviewType.Total -> getString(R.string.review_title_all_transactions)
        }

    private fun editTransaction(id: UUID) {
        val transactionIntent = TransactionActivity.newIntent(requireContext(), id)
        startActivity(transactionIntent)
    }

    private fun deleteTransaction(transaction: Transaction) {
        val oldTransactionNotification = toNotification(mDatabase, transaction)
        GlobalBus.post(TransactionNotificationPair(oldTransactionNotification, null))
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
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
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
        GlobalBus.post(
            TransactionNotificationPair(
                oldTransactionNotification,
                newTransactionNotification
            )
        )
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
    }

    private fun changeReceiverTransaction(transaction: Transaction, receiver: Receiver) {
//        if (transaction.otherTransactionId == null) {
        val oldTransactionNotification = toNotification(mDatabase, transaction)
        transaction.receiverId = receiver.id
        mDatabase.transactionDao.update(transaction)
        val newTransactionNotification = toNotification(mDatabase, transaction)
        GlobalBus.post(
            TransactionNotificationPair(
                oldTransactionNotification,
                newTransactionNotification
            )
        )
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
//        }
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
            GlobalBus.post(
                TransactionNotificationPair(
                    oldTransactionNotification,
                    newTransactionNotification
                )
            )
            GlobalBus.post(DataChangeNotification("Transaction", transaction))
        }
    }

    private fun changeProjectTransaction(transaction: Transaction, project: Project) {
//        if (transaction.otherTransactionId == null) {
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
        GlobalBus.post(
            TransactionNotificationPair(
                oldTransactionNotification,
                newTransactionNotification
            )
        )
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
//        }
    }

    private fun removeTransactionLocation(transactionId: UUID) {
        val dao = mDatabase.transactionDao
        if (dao.hasLocation(transactionId)) {
            val transaction = dao[transactionId]
            val oldTransactionNotification = toNotification(mDatabase, transaction)
            dao.removeLocation(transactionId)
            val newTransactionNotification = toNotification(mDatabase, transaction)
            GlobalBus.post(
                TransactionNotificationPair(
                    oldTransactionNotification,
                    newTransactionNotification
                )
            )
            GlobalBus.post(DataChangeNotification("TransactionLocation", null))
        }
    }

    private fun updateSelectionMode() {
        val selectionMode = tracker.hasSelection()

        lifecycleScope.launch {
            val currency = mDatabase.currencyRepo.mainCurrency.first()
            currency.setPreserveDecimals(preferenceAccessor.preserveDecimals)
            (activity as? SingleFragmentActivity)?.supportActionBar?.let { actionBar ->
                actionBar.title =
                    if (selectionMode)
                        tracker.selection.size().toString()
                    else
                        getTitle(mViewModel.reviewType.first())
                if (selectionMode) {
                    val selectedAmount =
                        mDatabase.transactionDao.sumTransactions(tracker.selection.map { it.getId() })
                    actionBar.subtitle = currency.amountToText(selectedAmount)
                } else {
                    actionBar.subtitle = null
                }
                actionBar.setHomeAsUpIndicator(if (selectionMode) R.drawable.ic_clear_black_24dp else R.drawable.ic_arrow_back_black_24dp)
            }
        }

        optionsMenu?.findItem(R.id.list_transaction_menu_filter)?.isVisible = !selectionMode
        optionsMenu?.findItem(R.id.list_transaction_menu_search)?.isVisible = !selectionMode
        optionsMenu?.findItem(R.id.delete_transaction)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.confirm_transaction)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.duplicate_transaction)?.isVisible =
            tracker.selection.size() == 1
        optionsMenu?.findItem(R.id.schedule_transaction)?.isVisible =
            tracker.selection.size() == 1
        optionsMenu?.findItem(R.id.change_receiver)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.change_category)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.change_project)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.remove_location)?.isVisible = selectionMode
    }

    private fun createSnackBar(text: String) =
        Snackbar.make(requireView(), text, Snackbar.LENGTH_INDEFINITE)
            .setAction(R.string.transactions_filter_hide_total_sum) {
                mViewModel.setSearchPattern("")
                mViewModel.setFilter(TransactionFilterModeEnum.None)
                optionsMenu?.findItem(R.id.list_transaction_menu_search)
                    ?.collapseActionView()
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
