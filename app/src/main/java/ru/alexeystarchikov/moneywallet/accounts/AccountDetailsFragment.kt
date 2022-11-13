package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.DisplayMetrics
import android.util.Log
import android.view.*
import androidx.activity.result.contract.ActivityResultContract
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.os.bundleOf
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.ViewModel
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
import ru.alexeystarchikov.moneywallet.*
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountDetailsBinding
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment.CategorySelectionDialogListener
import ru.alexeystarchikov.moneywallet.dialogs.ProjectSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.ReceiverSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue.TRANSACTION_NOTIFICATION_EVENT
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAllWidgets
import ru.alexeystarchikov.moneywallet.models.*
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.viewModels.AccountDetailsViewModel
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.*
import javax.inject.Inject
import kotlin.math.max

class AccountDetailsFragment : FragmentBase(), OnBackPressed, MenuProvider {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var eventBus: EventBus

    private var _binding: FragmentAccountDetailsBinding? = null
    private val binding get() = _binding!!
    private var snackbar: Snackbar? = null
    private var adapter: TransactionAdapter? = null
    private var mAccount: Account? = null
    private var mAccountWithCurrency: AccountWithCurrency? = null
    private var mCurrency: Currency? = null
    private var mDetails: Map<String, String>? = null
    private var optionsMenu: Menu? = null
    private lateinit var mViewModel: AccountDetailsViewModel
    private var tracker: SelectionTracker<String>? = null
    private var selectionMode = false
    private var searchActive = false
    private val transactionEditObserver =
        registerForActivityResult(TransactionEditContract()) { changed ->
            if (changed) adapter?.clearBalance()
        }
    private lateinit var job: Job

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (arguments == null)
            requireActivity().onBackPressedDispatcher.onBackPressed()

        val accountId = requireArguments().getUUID(ARG_ACCOUNT_ID)
        val accountType = AccountType.fromInt(requireArguments().getInt(ARG_ACCOUNT_TYPE, 0))

        (requireActivity().application as App).appComponent.inject(this)

        var klass: Class<*>? = null
        try {
            klass =
                Class.forName(BuildConfig.APPLICATION_ID + ".viewModels." + accountType.name + "AccountDetailsViewModel")
        } catch (ignored: ClassNotFoundException) {
        }
        if (klass == null)
            klass = AccountDetailsViewModel::class.java
        mViewModel = ViewModelProvider(
            requireActivity(),
            mViewModelFactory
        )[klass as Class<ViewModel>] as AccountDetailsViewModel

        mViewModel.setAccountId(accountId)

        requireActivity().title = null

        mAccountWithCurrency = mDatabase.accountDao.getWithCurrency(accountId)
        mAccount = mDatabase.accountDao[accountId] ?: mDatabase.accountDao.first()
        mCurrency = mDatabase.currencyDao[mAccount!!.currencyId]
        mCurrency?.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(requireContext()))

        mLastFilterState = savedInstanceState?.getString("searchState") ?: ""
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("searchState", mLastFilterState)
        super.onSaveInstanceState(outState)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAccountDetailsBinding.inflate(inflater, container, false)
        binding.newTransaction.setOnClickListener { newTransactionClick() }
        bindView()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)

        mViewModel.filter().observe(viewLifecycleOwner) { filter: TransactionFilterModeEnum ->
            var query = ""
            optionsMenu?.findItem(R.id.account_details_menu_search)?.let { item ->
                val searchView = item.actionView as? SearchView
                query = searchView?.query?.toString() ?: ""
            }
            updateUI(query, filter)
        }

        lifecycleScope.launchWhenResumed {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.additionalDetails.collect {
                    it.forEach { i -> Log.d("ACCOUNT", "${i.key}=${i.value}") }
                    mDetails = it
                }
            }
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_account_details, menu)
        optionsMenu = menu
        val menuItem = menu.findItem(R.id.account_details_menu_search)
        val searchView = menuItem.actionView as SearchView
        requireContext().changeSearchViewTextColor(searchView)
        menu.findItem(R.id.account_details_menu_search)
            .setOnActionExpandListener(object : MenuItem.OnActionExpandListener {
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
        val query = mLastFilterState!!.substring(mLastFilterState!!.indexOf("_") + 1)
        if (mLastFilterState != null && query.isNotBlank()) {
            searchView.isIconified = true
            searchView.onActionViewExpanded()
            searchView.setQuery(query, false)
            searchView.isFocusable = true
            menuItem.expandActionView()
        }
        lifecycleScope.launchWhenStarted {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                searchView.collectLatestChange { searchText: String ->
                    val filterMode = mViewModel.filter().value
                    updateUI(searchText, filterMode ?: TransactionFilterModeEnum.None)
                }
            }
        }
        mViewModel.filter().removeObservers(this)
        mViewModel.filter().observe(this) { filter: TransactionFilterModeEnum ->
            when (filter) {
                TransactionFilterModeEnum.None -> {
                    optionsMenu?.findItem(R.id.list_transaction_menu_filter)
                        ?.setIcon(R.drawable.ic_filter_none_white_24dp)
                    optionsMenu?.findItem(R.id.menu_filter_none)?.isChecked = true
                }
                TransactionFilterModeEnum.NotConfirmedOnly -> {
                    optionsMenu?.findItem(R.id.list_transaction_menu_filter)
                        ?.setIcon(R.drawable.ic_filter_not_confirmed_white_24dp)
                    optionsMenu?.findItem(R.id.menu_filter_not_confirmed)?.isChecked = true
                }
                TransactionFilterModeEnum.ConfirmedOnly -> {
                    optionsMenu?.findItem(R.id.list_transaction_menu_filter)
                        ?.setIcon(R.drawable.ic_filter_confirmed_white_24dp)
                    optionsMenu?.findItem(R.id.menu_filter_confirmed)?.isChecked = true
                }
                TransactionFilterModeEnum.ExcludeTransfers -> {
                    optionsMenu?.findItem(R.id.list_transaction_menu_filter)
                        ?.setIcon(R.drawable.ic_filter_no_transfers_white_24dp)
                    optionsMenu?.findItem(R.id.menu_filter_no_transfers)?.isChecked = true
                }
                TransactionFilterModeEnum.TransfersOnly -> {
                    optionsMenu?.findItem(R.id.list_transaction_menu_filter)
                        ?.setIcon(R.drawable.ic_filter_transfers_only_white_24dp)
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

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.account_details_match_balance -> {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.account_details_match_balance)
                    .setMessage(R.string.account_details_match_balance_description)
                    .setCancelable(false)
                    .setPositiveButton(R.string.account_details_match_balance) { _: DialogInterface?, _: Int ->
                        //Ask for amount
                        var amount = mDatabase.accountDao.getBalance(mAccount!!.id)
                        amount = amount
                            .scaleByPowerOfTen(mCurrency!!.digits)
                        amount = amount
                            .round(
                                MathContext(
                                    amount.abs().toInt().toString().length,
                                    RoundingMode.HALF_EVEN
                                )
                            )
                            .scaleByPowerOfTen(-mCurrency!!.digits)
                        val amountDialog = AmountDialogFragment.newInstance(
                            amount,
                            mCurrency!!,
                            amount < BigDecimal.ZERO
                        )
                        amountDialog.setAmountDialogListener {
                            val accountBalance = mDatabase.accountDao.getBalance(mAccount!!.id)
                            val difference = it.subtract(accountBalance)
                            val diff = difference
                                .scaleByPowerOfTen(mCurrency!!.digits)
                                .abs()
                            if (diff > BigDecimal.ONE) {
                                AlertDialog.Builder(requireContext())
                                    .setTitle(R.string.account_details_matching_balance)
                                    .setMessage(
                                        String.format(
                                            getString(R.string.account_details_matching_balance_create_transaction),
                                            mCurrency!!.amountToText(difference),
                                            mAccount!!.name,
                                            mCurrency!!.amountToText(it)
                                        )
                                    )
                                    .setNegativeButton(R.string.dialog_no, null)
                                    .setPositiveButton(R.string.dialog_yes) { _: DialogInterface?, _: Int ->
                                        mAccount!!.balance = accountBalance.add(difference)
                                        mDatabase.accountDao.update(mAccount!!)
                                        val transaction = Transaction()
                                        transaction.amount = difference
                                        transaction.accountId = mAccount!!.id
                                        transaction.isConfirmed = true
                                        transaction.date =
                                            Calendar.getInstance(Locale.getDefault()).time
                                        transaction.memo =
                                            getString(R.string.account_details_matching_balance)
                                        mDatabase.transactionDao.add(transaction)
                                        eventBus.publish(
                                            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                                            DataChangeNotification("Transaction", transaction)
                                        )
                                        updateAllWidgets(activity)
                                        val newTransactionNotification =
                                            toNotification(mDatabase, transaction)
                                        eventBus.publish(
                                            TRANSACTION_NOTIFICATION_EVENT,
                                            TransactionNotificationPair(
                                                null,
                                                newTransactionNotification
                                            )
                                        )
                                    }
                                    .setCancelable(false)
                                    .show()
                            } else {
                                AlertDialog.Builder(requireContext())
                                    .setTitle(R.string.account_details_matching_balance)
                                    .setMessage(
                                        String.format(
                                            getString(R.string.account_details_matching_balance_nothing_to_match),
                                            mCurrency!!.amountToText(amount),
                                            mAccount!!.name,
                                            mCurrency!!.amountToText(mAccount!!.balance)
                                        )
                                    )
                                    .setNeutralButton(R.string.dialog_ok, null)
                                    .setCancelable(false)
                                    .show()
                            }
                        }

                        amountDialog.show(
                            requireActivity().supportFragmentManager,
                            "InitialBalanceEditDialog"
                        )
                    }
                    .setNegativeButton(R.string.dialog_no, null)
                    .show()
                return true
            }
            R.id.account_details_menu_edit -> {
                val accountEditIntent =
                    AccountEditActivity.newIntent(context, mAccount!!.id, mAccount!!.type)
                startActivity(accountEditIntent)
                return true
            }
            R.id.account_details_menu_delete -> {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.account_delete_title)
                    .setPositiveButton(R.string.account_delete_button_yes) { _: DialogInterface?, _: Int ->
                        val ids = mDatabase.accountDao.getRelatedAccounts(mAccount!!.id)
                        mDatabase.accountDao.remove(mAccount!!)
                        var i = 0
                        while (i < ids.size) {
                            val otherAccount = mDatabase.accountDao[ids[i]]
                            if (otherAccount != null) {
                                otherAccount.balance =
                                    mDatabase.accountDao.getBalance(otherAccount.id)
                                mDatabase.accountDao.update(otherAccount)
                            }
                            ++i
                        }
                        eventBus.publish(
                            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                            DataChangeNotification("Account", null)
                        )
                        //Clearing "Review" data
                        requireActivity().apply {
                            PreferencesHelper.resetDashboard(this)
                            this.onBackPressedDispatcher.onBackPressed()
                        }
                    }
                    .setNegativeButton(R.string.dialog_cancel, null)
                    .setCancelable(true)
                    .setMessage(
                        String.format(
                            getString(R.string.account_delete_message),
                            mAccount!!.name
                        )
                    )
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
                            var maxPosition = -1
                            for (key in tracker!!.selection) {
                                val transaction = mDatabase.transactionDao[key.getId()]
                                if (transaction != null) { //Could be null since deleting transfers delete both transactions
                                    maxPosition =
                                        max(maxPosition, deleteTransaction(transaction))
                                }
                            }
                            eventBus.publish(
                                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                                DataChangeNotification("Transaction", null)
                            )
                            adapter?.waitForList(maxPosition - tracker!!.selection.size() + 1)
                            tracker?.clearSelection()
//                                adapter?.refresh()
                            PreferencesHelper.resetDashboard(requireContext())
                            updateAllWidgets(requireContext())
                        }
                        .show()
                }
                return true
            }
            R.id.confirm_transaction -> {
                if (tracker!!.hasSelection()) {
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
                            val transactionDao = mDatabase.transactionDao
                            for (key in tracker!!.selection) {
                                val transaction = transactionDao[key.getId()]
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
                    val transactionIntent = TransactionActivity.newIntent(
                        requireContext(),
                        transactionId = tracker!!.selection.iterator().next().getId(),
                        duplicate = true
                    )
                    startActivity(transactionIntent)
                    tracker!!.clearSelection()
                }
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
                    val fragment =
                        ReceiverSelectionDialogFragment.newInstance(emptyGuid(), true)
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
                                AlertDialog.Builder(requireContext())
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
                val fragment = ProjectSelectionDialogFragment.newInstance(emptyGuid())
                fragment.setOnProjectSelectionDialogListener { project: Project ->
                    AlertDialog.Builder(requireContext())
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

                return true
            }
            R.id.remove_location -> {
                AlertDialog.Builder(requireContext())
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
                return true
            }
            R.id.show_details ->
                if (mDetails != null) {
                    requireActivity().supportFragmentManager.let {
                        AccountDetailsBottomSheetFragment.newInstance(
                            mAccountWithCurrency!!,
                            mDetails!!
                        ).apply {
//                        onEditAccount = { editAccount(it) }
//                        onDeleteAccount = { deleteAccount(it) }
                            show(it, tag)
                        }
                    }
                }
        }
        return false
    }

    override fun onDestroyView() {
        super.onDestroyView()
        snackbar = null
        _binding = null
    }

    override fun onDestroy() {
        super.onDestroy()
        transactionEditObserver.unregister()
    }

    private fun newTransactionClick() {
        val transactionIntent =
            TransactionActivity.newIntentForAccount(requireContext(), mAccount!!.id)
        startActivity(transactionIntent)
    }

    private fun bindView() {
        //Setting toolbar
        (activity as? AppCompatActivity)?.setSupportActionBar(binding.toolbar)
        binding.transactionRecyclerView.layoutManager = LinearLayoutManager(activity)
        binding.transactionRecyclerView.addOnScrollListener(object :
            RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) binding.newTransaction.show()
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0 || dy < 0 && _binding?.newTransaction?.isShown == true) _binding?.newTransaction?.hide()
            }
        })
        lifecycleScope.launch {
            if (mAccount!!.type == AccountType.BankAccount || mAccount!!.type == AccountType.CreditCard || mAccount!!.type == AccountType.DebitCard) {
                binding.confirmedBalanceLayout.visibility = View.VISIBLE
                mDatabase.accountDao.getConfirmedBalance(mAccount!!.id)
                    .collect { confirmedBalance: BigDecimal? ->
                        binding.accountConfirmedBalance.text =
                            mCurrency!!.amountToText(confirmedBalance)
                    }
            } else {
                binding.confirmedBalanceLayout.visibility = View.GONE
            }
        }

        lifecycleScope.launch {
            mDatabase.accountDao.getLive(mAccount!!.id)
                .collect { account: Account? ->
                    if (account == null) return@collect

                    mAccount = account
                    adapter?.setAccount(account)
                    mCurrency = mDatabase.currencyDao[mAccount!!.currencyId]
                    mCurrency?.setPreserveDecimals(
                        PreferencesHelper.getPreserveDecimals(
                            requireContext()
                        )
                    )
                    if (mAccount!!.hasImage() && mAccount!!.image != null) {
                        try {
                            val bmp = decodeSampledBitmapFromResource(mAccount!!.image!!, 100, 100)
                            binding.image.setImageBitmap(bmp)
                        } catch (e: Exception) {
                            binding.image.setImageResource(mAccount!!.type.getImageResource())
                        }
                    } else {
                        binding.image.setImageResource(mAccount!!.type.getImageResource())
                    }
                    val searchView =
                        optionsMenu?.findItem(R.id.account_details_menu_search)?.actionView as? SearchView
                    val searchModeActive = searchView?.isIconified == false

                    val screenWidth = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val windowMetrics = requireActivity().windowManager.currentWindowMetrics
                        val insets = windowMetrics.windowInsets
                            .getInsetsIgnoringVisibility(WindowInsets.Type.systemBars())
                        windowMetrics.bounds.width() - insets.left - insets.right
                    } else {
                        val displayMetrics = DisplayMetrics()
                        requireActivity().windowManager.defaultDisplay.getMetrics(displayMetrics)
                        displayMetrics.widthPixels
                    }

                    val px = getPixels(24 * 4 + 8 * 6 + 24 + 8 + 4 + 44, requireContext())
                    binding.name.apply {
                        maxWidth = screenWidth - px
                        text = if (searchModeActive) null else mAccount!!.name
                    }
                    if (mAccount!!.balance == null) {
                        mAccount!!.balance = mDatabase.accountDao.getBalance(mAccount!!.id)
                    }
                    val balance = mDatabase.accountDao.getBalance(mAccount!!.id)
                    if (mAccount!!.balance == null || mAccount!!.balance!!.compareTo(balance) != 0) {
                        mAccount!!.balance = balance
                        mDatabase.accountDao.update(mAccount!!)
                        return@collect
                    }
                    binding.balance.text = if (searchModeActive) null else balanceText
                    if (account.description != null && account.description!!.trim { it <= ' ' }
                            .isNotEmpty()) {
                        binding.memo.apply {
                            visibility = View.VISIBLE
                            text = account.description!!.trim { it <= ' ' }
                        }
                    } else {
                        binding.memo.visibility = View.GONE
                    }
                }
        }
    }

    private var mLastFilterState: String? = null

    private fun updateUI(searchText: String, filter: TransactionFilterModeEnum) {
        val filterState = filter.toString() + "_" + searchText
        if (mLastFilterState == filterState)
            return
        mLastFilterState = filterState

        //Getting list of transactions and initializing RecyclerView
        if (::job.isInitialized)
            job.cancel()
        job = Job()
        adapter = TransactionAdapter(
            requireContext(), mDatabase, searchText, filter,
            { id: UUID ->
                if (!selectionMode) {
                    transactionEditObserver.launch(id)
                }
            },
            { id: UUID, pos: Int ->
                if (!selectionMode) {
                    selectionMode = true
                    tracker?.select(createSelectionKey(pos, id))
                }
            },
            mAccount!!
        ).apply {
            addLoadStateListener(loadStateListener)
        }
        viewLifecycleOwner.lifecycleScope.launch(job) {
            adapter!!.transactionsPager.flow
                .onCompletion { adapter?.removeLoadStateListener(loadStateListener) }
                .collectLatest { pagingData ->
                    selectionMode = false
                    updateSelectionMode()
                    adapter?.setPagedList(pagingData)
                }
        }
        binding.transactionRecyclerView.adapter = adapter
        tracker = SelectionTracker.Builder(
            "mySelection",
            binding.transactionRecyclerView,
            object : ItemKeyProvider<String>(SCOPE_MAPPED) {
                override fun getKey(position: Int): String {
                    val viewHolder =
                        binding.transactionRecyclerView.findViewHolderForAdapterPosition(position) as IdHolder
                    return createSelectionKey(position, viewHolder.id)
                }

                override fun getPosition(key: String): Int =
                    key.getPosition()
            },
            object : ItemDetailsLookup<String>() {
                override fun getItemDetails(e: MotionEvent): ItemDetails<String>? {
                    val view = _binding?.transactionRecyclerView?.findChildViewUnder(e.x, e.y)
                    if (view != null) {
                        val vh = binding.transactionRecyclerView.getChildViewHolder(view)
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
        }).build().apply {
            addObserver(object : SelectionTracker.SelectionObserver<String>() {
                override fun onItemStateChanged(key: String, selected: Boolean) {
                    if (!tracker!!.hasSelection()) {
                        selectionMode = false
                    }
                    updateSelectionMode()
                }
            })
        }
        adapter?.setTracker(tracker)
        if (searchText.isNotBlank() || filter.isNotNone) {
            lifecycleScope.launch {
                combine(
                    mDatabase.transactionDao.getSumForAccount(mAccount!!.id, searchText, filter),
                    mDatabase.transactionDao.getCountForAccount(mAccount!!.id, searchText, filter)
                ) { amount, count -> Pair(amount, count) }
                    .collectLatest {
                        val text = getString(
                            R.string.transactions_filter_total_sum,
                            mCurrency!!.amountToText(it.first),
                            it.second
                        )
                        if (snackbar == null) {
                            snackbar =
                                Snackbar.make(binding.clayout, text, Snackbar.LENGTH_INDEFINITE)
                                    .setAction(R.string.transactions_filter_hide_total_sum) {
                                        mViewModel.setFilter(TransactionFilterModeEnum.None)
                                        val menuItem =
                                            optionsMenu?.findItem(R.id.account_details_menu_search)
                                        menuItem?.collapseActionView()
                                    }
                                    .addCallback(object : Snackbar.Callback() {
                                        var paddingBottom = 0

                                        override fun onShown(sb: Snackbar) {
                                            if (_binding?.transactionRecyclerView != null) {
                                                paddingBottom =
                                                    binding.transactionRecyclerView.paddingBottom
                                                val offset = sb.view.height
                                                binding.transactionRecyclerView.setPadding(
                                                    binding.transactionRecyclerView.paddingLeft,
                                                    binding.transactionRecyclerView.paddingTop,
                                                    binding.transactionRecyclerView.paddingRight,
                                                    offset
                                                )
                                            }
                                        }

                                        override fun onDismissed(
                                            transientBottomBar: Snackbar?,
                                            event: Int
                                        ) {
                                            if (_binding?.transactionRecyclerView != null)
                                                binding.transactionRecyclerView.setPadding(
                                                    binding.transactionRecyclerView.paddingLeft,
                                                    binding.transactionRecyclerView.paddingTop,
                                                    binding.transactionRecyclerView.paddingRight,
                                                    paddingBottom
                                                )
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

    private val loadStateListener = { loadState: CombinedLoadStates ->
        if (loadState.source.refresh is LoadState.NotLoading)
            adapter?.loaded()
        _binding?.noTransactions?.visibility =
            if ((loadState.source.refresh is LoadState.NotLoading && loadState.append.endOfPaginationReached && (adapter?.itemCount
                    ?: 0) < 1)
            ) View.VISIBLE else View.GONE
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
        eventBus.publish(
            TRANSACTION_NOTIFICATION_EVENT,
            TransactionNotificationPair(oldTransactionNotification, null)
        )
        var account = mDatabase.accountDao[transaction.accountId]
        var balance =
            mDatabase.accountDao.getBalance(transaction.accountId).subtract(transaction.amount)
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
            balance = mDatabase.accountDao.getBalance(otherTransaction.accountId)
                .subtract(otherTransaction.amount)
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
            if (transaction!!.otherTransactionId != null) {
                dao.removeLocation(transaction.otherTransactionId!!)
            }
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
        if (_binding == null)
            return

        binding.name.text = when {
            searchActive -> null
            selectionMode -> tracker!!.selection.size().toString()
            else -> mAccount!!.name
        }
        binding.balance.text = when {
            searchActive -> null
            selectionMode -> mCurrency!!.amountToText(
                mDatabase.transactionDao.sumTransactionsForAccount(
                    tracker!!.selection.map { it.getId() }
                )
            )
            else -> balanceText
        }
        binding.toolbar.setNavigationIcon(if (selectionMode) R.drawable.ic_clear_white_24dp else R.drawable.ic_arrow_back_white_24dp)
        optionsMenu?.findItem(R.id.list_transaction_menu_filter)?.isVisible = !selectionMode
        optionsMenu?.findItem(R.id.account_details_menu_search)?.isVisible = !selectionMode
        optionsMenu?.findItem(R.id.account_details_match_balance)?.isVisible = !selectionMode
        optionsMenu?.findItem(R.id.account_details_menu_edit)?.isVisible = !selectionMode
        optionsMenu?.findItem(R.id.account_details_menu_delete)?.isVisible = !selectionMode
        optionsMenu?.findItem(R.id.delete_transaction)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.confirm_transaction)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.duplicate_transaction)?.isVisible =
            tracker!!.selection.size() == 1
        optionsMenu?.findItem(R.id.schedule_transaction)?.isVisible =
            tracker?.selection?.size() == 1
        optionsMenu?.findItem(R.id.change_receiver)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.change_category)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.change_project)?.isVisible = selectionMode
        optionsMenu?.findItem(R.id.remove_location)?.isVisible = selectionMode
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

    internal class TransactionEditContract : ActivityResultContract<UUID?, Boolean>() {
        override fun createIntent(context: Context, input: UUID?): Intent {
            return TransactionActivity.newIntent(context, input!!)
        }

        override fun parseResult(resultCode: Int, intent: Intent?): Boolean {
            return intent != null && intent.getBooleanExtra("Changed", false)
        }
    }

    companion object {
        private const val ARG_ACCOUNT_ID = "ACCOUNT_ID"
        private const val ARG_ACCOUNT_TYPE = "ACCOUNT_TYPE"

        fun newInstance(accountId: UUID, accountType: AccountType): AccountDetailsFragment =
            AccountDetailsFragment().apply {
                arguments = bundleOf(
                    ARG_ACCOUNT_ID to accountId.asString(),
                    ARG_ACCOUNT_TYPE to accountType.value
                )
            }
    }
}
