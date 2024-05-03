package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContract
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.os.bundleOf
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.paging.CombinedLoadStates
import androidx.paging.LoadState
import androidx.recyclerview.selection.SelectionTracker
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.accounts.application.AccountDetailsViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment.CategorySelectionDialogListener
import ru.alexeystarchikov.moneywallet.dialogs.ProjectSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.ReceiverSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAllWidgets
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getId
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.max

@AndroidEntryPoint
class AccountDetailsFragment : FragmentBase(), MenuProvider {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var preferenceAccessor: TransactionPreferenceAccessor

    @Inject
    lateinit var dashboardStorage: DashboardTotalsStorage

//    private var _binding: FragmentAccountDetailsBinding? = null
//    private val binding get() = _binding!!

    private var snackbar: Snackbar? = null
    private lateinit var adapter: TransactionAdapter
    private var optionsMenu: Menu? = null
    private lateinit var mViewModel: AccountDetailsViewModel
    private lateinit var tracker: SelectionTracker<String>
    private var searchActive = false
    private val transactionEditObserver =
        registerForActivityResult(TransactionEditContract()) { changed ->
            if (changed) adapter.clearBalance()
        }

    private val _searchModeFlow = MutableSharedFlow<Boolean>(1)
    private val _selectedCountFlow = MutableSharedFlow<Int>(1)

    private val sdf = SimpleDateFormat("LLLL yy", Locale.getDefault())
    private var transactionsDate: String = ""
    private var transactionsDateToast: Toast? = null
    private var forceGoBack = false

    private fun accountSelectAndSearchFlow() = combine(
        _searchModeFlow,
        _selectedCountFlow.map { it > 0 },
        mViewModel.accountFlow
    ) { search, select, accountInfo -> Triple(search, select, accountInfo) }

//    private fun accountNameFlow() =
//        combine(
//            accountSelectAndSearchFlow(),
//            _selectedCountFlow
//        ) { (search, select, accountInfo), count ->
//            when {
//                search -> null
//                select -> count.toString()
//                else -> accountInfo.account.name
//            }
//        }

//    private fun balanceTextFlow() =
//        accountSelectAndSearchFlow().map { (search, select, accountInfo) ->
//            if (search)
//                return@map null
//
//            if (select)
//                return@map accountInfo.currency.amountToText(
//                    mDatabase.transactionDao.sumTransactionsForAccount(
//                        tracker.selection.map { it.getId() }
//                    )
//                )
//
//            val balance = accountInfo.account.balance ?: BigDecimal.ZERO
//            val absAmountText = accountInfo.currency.amountToText(balance.abs())
//            val text = if (accountInfo.account.type == AccountType.Loan) {
//                when {
//                    balance > BigDecimal.ZERO -> {
//                        getString(R.string.account_loan_owes_you) + " " + absAmountText
//                    }
//
//                    balance < BigDecimal.ZERO -> {
//                        getString(R.string.account_loan_you_owe) + " " + absAmountText
//                    }
//
//                    else -> {
//                        getString(R.string.dialog_ok)
//                    }
//                }
//            } else {
//                accountInfo.currency.amountToText(balance)
//            }
//            return@map text
//        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (arguments == null)
            requireActivity().onBackPressedDispatcher.onBackPressed()

        val accountId = requireArguments().getUUID(ARG_ACCOUNT_ID)
        val accountType = AccountType.fromInt(requireArguments().getInt(ARG_ACCOUNT_TYPE, 0))

        var klass: Class<*>? = null
        try {
            klass =
                Class.forName(BuildConfig.APPLICATION_ID + ".viewModels." + accountType.name + "AccountDetailsViewModel")
        } catch (ignored: ClassNotFoundException) {
        }
        if (klass == null)
            klass = AccountDetailsViewModel::class.java
//        mViewModel = ViewModelProvider(
//            requireActivity(),
//            factory
//        )[klass as Class<ViewModel>] as AccountDetailsViewModel

        mViewModel.setAccountId(accountId)

        requireActivity().title = null

        searchActive = savedInstanceState?.getBoolean("searchActive", false) ?: false
        _searchModeFlow.tryEmit(searchActive)

        requireActivity().onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
//            Log.d(
//                "account details",
//                "onBackPressedCallback tracker.hasSelection()=${if (::tracker.isInitialized) tracker.hasSelection() else null} mViewModel.hasAnyFilter()=${mViewModel.hasAnyFilter()}"
//            )
//            if (!forceGoBack && ::tracker.isInitialized && tracker.hasSelection()) {
//                tracker.clearSelection()
//            } else if (!forceGoBack && mViewModel.hasAnyFilter()) {
//                mViewModel.resetFilters()
//            } else {
//                this.remove()
//                activity?.onBackPressedDispatcher?.onBackPressed()
//            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putBoolean("searchActive", searchActive)
        if (::tracker.isInitialized)
            tracker.onSaveInstanceState(outState)
    }

//    override fun onCreateView(
//        inflater: LayoutInflater, container: ViewGroup?,
//        savedInstanceState: Bundle?
//    ): View {
//        Log.d("account details", "onCreateView")
//        _binding = FragmentAccountDetailsBinding.inflate(inflater, container, false)
//
//        // Setting toolbar color programmatically
//        binding.toolbar.setBackgroundColor(requireContext().systemPrimaryColor)
//
//        (activity as? AppCompatActivity)?.setSupportActionBar(binding.toolbar)
//
//        ViewCompat.setTransitionName(binding.image, "image")
//        ViewCompat.setTransitionName(binding.name, "name")
//        ViewCompat.setTransitionName(binding.balance, "balance")
//
//        binding.transactionRecyclerView.layoutManager = LinearLayoutManager(context)
//        binding.transactionRecyclerView.addOnScrollListener(object :
//            RecyclerView.OnScrollListener() {
//            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
//                if (newState == RecyclerView.SCROLL_STATE_IDLE) _binding?.newTransaction?.show()
//
//                // Show toast with month of the top most transaction
//                val position =
//                    (recyclerView.layoutManager as LinearLayoutManager).findFirstVisibleItemPosition()
//                if (position >= 0)
//                    adapter.getItemAtPosition(position)?.let {
//                        val newDate = sdf.format(it.date)
//                        if (transactionsDate != newDate) {// || toast == null) {
//                            Log.d("transactions", "newDate=$newDate")
//                            transactionsDate = newDate
//                            transactionsDateToast?.cancel()
//                            transactionsDateToast = Toast.makeText(
//                                requireContext(),
//                                transactionsDate,
//                                Toast.LENGTH_LONG
//                            )
//                            transactionsDateToast?.show()
//                        }
//                    }
//            }
//
//            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
//                if (dy > 0 || dy < 0 && _binding?.newTransaction?.isShown == true) _binding?.newTransaction?.hide()
//            }
//        })
//
//        binding.newTransaction.setOnClickListener { newTransactionClick() }
//
////        binding.accountImageAndName.setOnClickListener { if (::tracker.isInitialized && !tracker.hasSelection() && !searchActive) showAccountDetails() }
//
//        lifecycleScope.launch {
//            mViewModel.accountFlow.take(1).collect { account ->
//                Log.d("account details", "onCreateView accountFlow=$account")
//
//                adapter = TransactionAdapter(
//                    preserveDecimals = preferenceAccessor.preserveDecimals,
//                    dateFormat = preferenceAccessor.dateFormat,
//                    showTime = preferenceAccessor.showTime,
//                    mDatabase,
//                    { id: UUID ->
//                        if (!tracker.hasSelection()) {
//                            transactionEditObserver.launch(id)
//                        }
//                    },
//                    { id: UUID, pos: Int ->
//                        if (!tracker.hasSelection()) {
//                            tracker.select(createSelectionKey(pos, id))
//                        }
//                    },
//                    account.account
//                ).apply {
//                    addLoadStateListener(loadStateListener)
//                }
//                binding.transactionRecyclerView.adapter = adapter
//
//                tracker = SelectionTracker.Builder(
//                    "mySelection",
//                    binding.transactionRecyclerView,
//                    object : ItemKeyProvider<String>(SCOPE_MAPPED) {
//                        override fun getKey(position: Int): String {
//                            val viewHolder =
//                                _binding?.transactionRecyclerView?.findViewHolderForAdapterPosition(
//                                    position
//                                ) as? IdHolder ?: return ""
//                            return createSelectionKey(position, viewHolder.id)
//                        }
//
//                        override fun getPosition(key: String): Int =
//                            key.getPosition()
//                    },
//                    object : ItemDetailsLookup<String>() {
//                        override fun getItemDetails(e: MotionEvent): ItemDetails<String>? {
//                            val view =
//                                _binding?.transactionRecyclerView?.findChildViewUnder(e.x, e.y)
//                            if (view != null) {
//                                val vh = binding.transactionRecyclerView.getChildViewHolder(view)
//                                if (vh != null) {
//                                    return object : ItemDetails<String>() {
//                                        override fun getPosition(): Int = vh.bindingAdapterPosition
//
//                                        override fun getSelectionKey(): String = createSelectionKey(
//                                            vh.bindingAdapterPosition,
//                                            (vh as IdHolder).id
//                                        )
//                                    }
//                                }
//                            }
//                            return null
//                        }
//                    },
//                    StorageStrategy.createStringStorage()
//                ).withSelectionPredicate(SelectionPredicates.createSelectAnything()).build()
//                tracker.onRestoreInstanceState(savedInstanceState)
//                _selectedCountFlow.tryEmit(tracker.selection.size())
//                tracker.addObserver(object : SelectionTracker.SelectionObserver<String>() {
//                    override fun onItemStateChanged(key: String, selected: Boolean) {
//                        Log.d(
//                            "account details",
//                            "key='$key' selected=$selected count=${tracker.selection.size()}"
//                        )
//                        _selectedCountFlow.tryEmit(tracker.selection.size())
//                        updateSelectionMode()
//                    }
//                })
//                adapter.setTracker(tracker)
//
//                CoroutineScope(Dispatchers.IO).launch {
//                    launch {
//                        mViewModel.getTransactionsOld()
//                            .distinctUntilChanged()
//                            .onCompletion { adapter.removeLoadStateListener(loadStateListener) }
//                            .collectLatest {
//                                Log.d("account details", "mViewModel.getTransactions $it")
//                                adapter.setPagedList(it)
//                                adapter.getItemAtPosition(0)?.let { transaction ->
//                                    transactionsDate = sdf.format(transaction.date)
//                                } ?: run {
//                                    transactionsDate = ""
//                                }
//                            }
//                    }
//                }
//            }
//        }
//
//        return binding.root
//    }

//    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
//        super.onViewCreated(view, savedInstanceState)
//
//        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
//
//        lifecycleScope.launch {
////                launch {
////                    mViewModel.searchPattern.collect {
////                        val searchView = optionsMenu?.findItem(R.id.list_transaction_menu_search)?.actionView as? SearchView
////                        searchView?.setQuery(it, false)
////                    }
////                }
//            launch {
//                mViewModel.accountFlow
//                    .onEach {
//                        it.currency.setPreserveDecimals(preferenceAccessor.preserveDecimals)
//                    }
//                    .map { it.account }
//                    .collect { account ->
//                        if (account.hasImage() && account.image != null) {
//                            try {
//                                val bmp =
//                                    decodeSampledBitmapFromResource(account.image!!, 100, 100)
//                                binding.image.setImageBitmap(bmp)
//                            } catch (e: Exception) {
//                                binding.image.setImageResource(account.type.getImageResource())
//                            }
//                        } else {
//                            binding.image.setImageResource(account.type.getImageResource())
//                        }
//                        val searchView =
//                            optionsMenu?.findItem(R.id.account_details_menu_search)?.actionView as? SearchView
//                        searchActive = searchView?.isIconified == false
//                        _searchModeFlow.tryEmit(searchActive)
//                        binding.image.isVisible = !searchActive && !tracker.hasSelection()
//
//                        val screenWidth = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
//                            val windowMetrics =
//                                requireActivity().windowManager.currentWindowMetrics
//                            val insets = windowMetrics.windowInsets
//                                .getInsetsIgnoringVisibility(WindowInsets.Type.systemBars())
//                            windowMetrics.bounds.width() - insets.left - insets.right
//                        } else {
//                            val displayMetrics = DisplayMetrics()
//                            requireActivity().windowManager.defaultDisplay.getMetrics(
//                                displayMetrics
//                            )
//                            displayMetrics.widthPixels
//                        }
//
//                        val px = requireContext().getPixels(24 * 4 + 8 * 6 + 24 + 8 + 4 + 44)
//                        binding.name.apply {
//                            maxWidth = screenWidth - px
//                            text = if (searchActive) null else account.name
//                        }
//                        if (account.balance == null) {
//                            account.balance = mDatabase.accountDao.getBalance(account.id)
//                        }
//                    }
//            }
//            launch {
//                balanceTextFlow().collect { binding.balance.text = it }
//            }
//            launch {
//                accountNameFlow().collect { binding.name.text = it }
//            }
//            launch {
//                mViewModel.getFilterPanelTextOld().collect { (amountText, count) ->
//                    val text = getString(
//                        R.string.transactions_filter_total_sum,
//                        amountText,
//                        count
//                    )
//                    if (snackbar == null) {
//                        snackbar = createSnackBar(text)
//                    } else {
//                        snackbar?.setText(text)
//                    }
//                    snackbar?.show()
//                }
//            }
//            launch {
//                // Hiding filter panel if no filter
//                mViewModel.hasAnyFiltering
//                    .onEach {
//                        Log.d("account details", "hasAnyFiltering $it")
//                        if (::adapter.isInitialized)
//                            adapter.setHasSearchOrFilter(it)
//                        // Clearing current selection
//                        if (::tracker.isInitialized) {
//                            if (!tracker.clearSelection())
//                            // If nothing to clear - just refresh UI state
//                            // Otherwise UI update will be triggered by selection change
//                                updateSelectionMode()
//                        }
//                    }
//                    .collect {
//                        if (!it)
//                            snackbar?.dismiss()
//                    }
//            }
//        }
//    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        Log.d("account details", "onCreateMenu")
//        menuInflater.inflate(R.menu.menu_account_details, menu)
        optionsMenu = menu
        val searchMenuItem = optionsMenu?.findItem(R.id.account_details_menu_search)
        val searchView = searchMenuItem?.actionView as? SearchView
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                searchView?.collectLatestChange {
                    Log.d("account details", "searchView.collectLatestChange=$it")
                    mViewModel.setSearchPattern(it)
                }
            }
        }
//        optionsMenu?.findItem(R.id.account_details_menu_search)
//            ?.setOnActionExpandListener(object : MenuItem.OnActionExpandListener {
//                override fun onMenuItemActionExpand(item: MenuItem): Boolean {
//                    searchActive = true
//                    updateSelectionMode()
//                    _searchModeFlow.tryEmit(searchActive)
//                    return true
//                }
//
//                override fun onMenuItemActionCollapse(item: MenuItem): Boolean {
//                    searchActive = false
//                    updateSelectionMode()
//                    _searchModeFlow.tryEmit(searchActive)
//                    return true
//                }
//            })
//        if (mViewModel.hasSearchPattern()) {
//            searchView?.isIconified = true
//            searchView?.onActionViewExpanded()
//            searchView?.setQuery(mViewModel.getSearchPattern(), false)
//            searchView?.isFocusable = true
//            searchMenuItem?.expandActionView()
//        }
//        lifecycleScope.launch {
//            mViewModel.hasProjection.collect {
//                optionsMenu?.findItem(R.id.menu_projection)?.isVisible = it
//            }
//        }
//        lifecycleScope.launch {
//            mViewModel.filter.collect {
//                when (it) {
//                    TransactionFilterModeEnum.None -> {
//                        optionsMenu?.findItem(R.id.list_transaction_menu_filter)
//                            ?.setIcon(R.drawable.ic_filter_none_black_24dp)
//                        optionsMenu?.findItem(R.id.menu_filter_none)?.isChecked = true
//                    }
//
//                    TransactionFilterModeEnum.NotConfirmedOnly -> {
//                        optionsMenu?.findItem(R.id.list_transaction_menu_filter)
//                            ?.setIcon(R.drawable.ic_filter_not_confirmed_black_24dp)
//                        optionsMenu?.findItem(R.id.menu_filter_not_confirmed)?.isChecked = true
//                    }
//
//                    TransactionFilterModeEnum.ConfirmedOnly -> {
//                        optionsMenu?.findItem(R.id.list_transaction_menu_filter)
//                            ?.setIcon(R.drawable.ic_filter_confirmed_black_24dp)
//                        optionsMenu?.findItem(R.id.menu_filter_confirmed)?.isChecked = true
//                    }
//
//                    TransactionFilterModeEnum.ExcludeTransfers -> {
//                        optionsMenu?.findItem(R.id.list_transaction_menu_filter)
//                            ?.setIcon(R.drawable.ic_filter_no_transfers_black_24dp)
//                        optionsMenu?.findItem(R.id.menu_filter_no_transfers)?.isChecked = true
//                    }
//
//                    TransactionFilterModeEnum.TransfersOnly -> {
//                        optionsMenu?.findItem(R.id.list_transaction_menu_filter)
//                            ?.setIcon(R.drawable.ic_filter_transfers_only_black_24dp)
//                        optionsMenu?.findItem(R.id.menu_filter_transfers_only)?.isChecked = true
//                    }
//
//                    TransactionFilterModeEnum.Incomes -> {
//                        optionsMenu?.findItem(R.id.list_transaction_menu_filter)
//                            ?.setIcon(R.drawable.ic_arrow_income_24dp)
//                        optionsMenu?.findItem(R.id.menu_filter_incomes)?.isChecked = true
//                    }
//
//                    TransactionFilterModeEnum.Expenses -> {
//                        optionsMenu?.findItem(R.id.list_transaction_menu_filter)
//                            ?.setIcon(R.drawable.ic_arrow_expense_24dp)
//                        optionsMenu?.findItem(R.id.menu_filter_expenses)?.isChecked = true
//                    }
//                }
//            }
//        }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
//        when (menuItem.itemId) {
//            R.id.account_details_match_balance -> {
//                lifecycleScope.launch {
//                    mViewModel.accountFlow.take(1).collect { accountInfo ->
//                        AlertDialog.Builder(requireContext())
//                            .setTitle(R.string.account_details_match_balance)
//                            .setMessage(R.string.account_details_match_balance_description)
//                            .setCancelable(false)
//                            .setPositiveButton(R.string.account_details_match_balance) { _: DialogInterface?, _: Int ->
//                                //Ask for amount
//                                val amount = mDatabase.accountDao.getBalance(accountInfo.account.id)
//                                    .setScale(accountInfo.currency.digits, RoundingMode.HALF_UP)
//                                    .round(MathContext.DECIMAL128)
//                                lifecycleScope.launch {
//                                    AmountDialogFragment.compute(
//                                        requireActivity().supportFragmentManager,
//                                        amount,
//                                        accountInfo.currency,
//                                        amount < BigDecimal.ZERO
//                                    ).collect {
//                                        val difference = it.subtract(accountInfo.account.balance!!)
//                                        val diff = difference
//                                            .scaleByPowerOfTen(accountInfo.currency.digits)
//                                            .abs()
//                                        if (diff > BigDecimal.ONE) {
//                                            AlertDialog.Builder(requireContext())
//                                                .setTitle(R.string.account_details_matching_balance)
//                                                .setMessage(
//                                                    String.format(
//                                                        getString(R.string.account_details_matching_balance_create_transaction),
//                                                        accountInfo.currency.amountToText(difference),
//                                                        accountInfo.account.name,
//                                                        accountInfo.currency.amountToText(it)
//                                                    )
//                                                )
//                                                .setNegativeButton(R.string.dialog_no, null)
//                                                .setPositiveButton(R.string.dialog_yes) { _: DialogInterface?, _: Int ->
//                                                    accountInfo.account.balance =
//                                                        accountInfo.account.balance!!.add(difference)
//                                                    mDatabase.accountDao.update(accountInfo.account)
//                                                    val transaction = Transaction()
//                                                    transaction.amount = difference
//                                                    transaction.accountId = accountInfo.account.id
//                                                    transaction.isConfirmed = true
//                                                    transaction.date =
//                                                        Calendar.getInstance(Locale.getDefault()).time
//                                                    transaction.memo =
//                                                        getString(R.string.account_details_matching_balance)
//                                                    mDatabase.transactionDao.add(transaction)
//                                                    GlobalBus.post(
//                                                        DataChangeNotification(
//                                                            "Transaction",
//                                                            transaction
//                                                        )
//                                                    )
//                                                    updateAllWidgets(activity)
//                                                    val newTransactionNotification =
//                                                        toNotification(mDatabase, transaction)
//                                                    GlobalBus.post(
//                                                        TransactionNotificationPair(
//                                                            null,
//                                                            newTransactionNotification
//                                                        )
//                                                    )
//                                                }
//                                                .setCancelable(false)
//                                                .show()
//                                        } else {
//                                            AlertDialog.Builder(requireContext())
//                                                .setTitle(R.string.account_details_matching_balance)
//                                                .setMessage(
//                                                    String.format(
//                                                        getString(R.string.account_details_matching_balance_nothing_to_match),
//                                                        accountInfo.currency.amountToText(amount),
//                                                        accountInfo.account.name,
//                                                        accountInfo.currency.amountToText(
//                                                            accountInfo.account.balance!!
//                                                        )
//                                                    )
//                                                )
//                                                .setNeutralButton(R.string.dialog_ok, null)
//                                                .setCancelable(false)
//                                                .show()
//                                        }
//                                    }
//                                }
//                            }
//                            .setNegativeButton(R.string.dialog_no, null)
//                            .show()
//                    }
//                }
//                return true
//            }
//
//            R.id.account_details_menu_edit -> {
//                lifecycleScope.launch {
//                    mViewModel.accountFlow.take(1).collect {
//                        val accountEditIntent =
//                            AccountEditActivity.newIntent(context, it.account.id, it.account.type)
//                        startActivity(accountEditIntent)
//                    }
//                }
//                return true
//            }
//
//            R.id.account_details_menu_delete -> {
//                lifecycleScope.launch {
//                    mViewModel.accountFlow.take(1).map { it.account }.collect { account ->
//                        AlertDialog.Builder(requireContext())
//                            .setTitle(R.string.account_delete_title)
//                            .setPositiveButton(R.string.account_delete_button_yes) { _: DialogInterface?, _: Int ->
//                                val ids = mDatabase.accountDao.getRelatedAccounts(account.id)
//                                mDatabase.accountDao.remove(account)
//                                var i = 0
//                                while (i < ids.size) {
//                                    val otherAccount = mDatabase.accountDao[ids[i]]
//                                    if (otherAccount != null) {
//                                        otherAccount.balance =
//                                            mDatabase.accountDao.getBalance(otherAccount.id)
//                                        mDatabase.accountDao.update(otherAccount)
//                                    }
//                                    ++i
//                                }
//                                GlobalBus.post(DataChangeNotification("Account", null))
//                                //Clearing "Review" data
//                                requireActivity().apply {
//                                    CoroutineScope(Dispatchers.IO).launch {
//                                        dashboardStorage.reset()
//                                    }
//                                    forceGoBack = true
//                                    this.onBackPressedDispatcher.onBackPressed()
//                                }
//                            }
//                            .setNegativeButton(R.string.dialog_cancel, null)
//                            .setCancelable(true)
//                            .setMessage(
//                                String.format(
//                                    getString(R.string.account_delete_message),
//                                    account.name
//                                )
//                            )
//                            .show()
//                    }
//                }
//                return true
//            }
//
//            R.id.menu_filter_none -> {
//                mViewModel.setFilter(TransactionFilterModeEnum.None)
//                return true
//            }
//
//            R.id.menu_filter_not_confirmed -> {
//                mViewModel.setFilter(TransactionFilterModeEnum.NotConfirmedOnly)
//                return true
//            }
//
//            R.id.menu_filter_confirmed -> {
//                mViewModel.setFilter(TransactionFilterModeEnum.ConfirmedOnly)
//                return true
//            }
//
//            R.id.menu_filter_no_transfers -> {
//                mViewModel.setFilter(TransactionFilterModeEnum.ExcludeTransfers)
//                return true
//            }
//
//            R.id.menu_filter_transfers_only -> {
//                mViewModel.setFilter(TransactionFilterModeEnum.TransfersOnly)
//                return true
//            }
//
//            R.id.menu_filter_incomes -> {
//                mViewModel.setFilter(TransactionFilterModeEnum.Incomes)
//                return true
//            }
//
//            R.id.menu_filter_expenses -> {
//                mViewModel.setFilter(TransactionFilterModeEnum.Expenses)
//                return true
//            }
//
//            R.id.delete_transaction -> {
//                if (tracker.hasSelection() && context != null) {
//                    AlertDialog.Builder(requireContext())
//                        .setTitle(R.string.transaction_delete_title)
//                        .setMessage(
//                            getString(
//                                R.string.transaction_delete_several_message,
//                                tracker.selection.size()
//                            )
//                        )
//                        .setNegativeButton(R.string.dialog_no, null)
//                        .setPositiveButton(R.string.budget_delete) { _: DialogInterface?, _: Int ->
//                            var maxPosition = -1
//                            for (key in tracker.selection) {
//                                val transaction = mDatabase.transactionDao[key.getId()]
//                                if (transaction != null) { //Could be null since deleting transfers delete both transactions
//                                    maxPosition =
//                                        max(maxPosition, deleteTransaction(transaction))
//                                }
//                            }
//                            GlobalBus.post(DataChangeNotification("Transaction", null))
//                            adapter.waitForList(maxPosition - tracker.selection.size() + 1)
//                            tracker.clearSelection()
////                                adapter?.refresh()
//                            updateAllWidgets(requireContext())
//                        }
//                        .show()
//                }
//                return true
//            }
//
//            R.id.confirm_transaction -> {
//                if (tracker.hasSelection()) {
//                    AlertDialog.Builder(requireContext())
//                        .setTitle(R.string.transaction_confirm_title)
//                        .setMessage(
//                            getString(
//                                R.string.transaction_confirm_several_message,
//                                tracker.selection.size()
//                            )
//                        )
//                        .setNegativeButton(R.string.dialog_no, null)
//                        .setPositiveButton(R.string.transaction_confirm) { _: DialogInterface?, _: Int ->
//                            val transactionDao = mDatabase.transactionDao
//                            for (key in tracker.selection) {
//                                val transaction = transactionDao[key.getId()]
//                                transaction?.let { confirmTransaction(it) }
//                            }
//                            tracker.clearSelection()
//                        }
//                        .show()
//                }
//                return true
//            }
//
//            R.id.duplicate_transaction -> {
//                if (!tracker.selection.isEmpty) {
//                    val transactionIntent = TransactionActivity.newIntent(
//                        requireContext(),
//                        transactionId = tracker.selection.iterator().next().getId(),
//                        duplicate = true
//                    )
//                    startActivity(transactionIntent)
//                    tracker.clearSelection()
//                }
//                return true
//            }
//
//            R.id.schedule_transaction -> {
//                val transactionIntent =
//                    TransactionActivity.newIntent(
//                        requireContext(),
//                        transactionId = tracker.selection.iterator().next().getId(),
//                        schedule = true
//                    )
//                startActivity(transactionIntent)
//                tracker.clearSelection()
//                return true
//            }
//
//            R.id.change_receiver -> {
//                val activity = activity as AppCompatActivity?
//                if (activity != null) {
//                    val fragment =
//                        ReceiverSelectionDialogFragment.newInstance(emptyGuid(), true)
//                    fragment.setOnReceiverSelectionDialogListener { receiver: Receiver ->
//                        AlertDialog.Builder(activity)
//                            .setTitle(R.string.transactions_change_receiver_title)
//                            .setMessage(
//                                getString(
//                                    R.string.transactions_change_receiver_message,
//                                    receiver.name,
//                                    tracker.selection.size()
//                                )
//                            )
//                            .setNegativeButton(R.string.dialog_cancel, null)
//                            .setPositiveButton(R.string.transactions_change_receiver) { _: DialogInterface?, _: Int ->
//                                val transactionDao = mDatabase.transactionDao
//                                for (key in tracker.selection) {
//                                    transactionDao[key.getId()]?.let { transaction ->
//                                        changeReceiverTransaction(transaction, receiver)
//                                        transaction.otherTransactionId?.let {
//                                            transactionDao[it]?.let { otherTransaction ->
//                                                changeReceiverTransaction(otherTransaction, receiver)
//                                            }
//                                        }
//                                    }
//                                }
//                                tracker.clearSelection()
//                            }
//                            .show()
//                    }
//                    fragment.show(activity.supportFragmentManager, "ChangeReceiver")
//                }
//                return true
//            }
//
//            R.id.change_category -> {
//                if (activity != null) {
//                    val fragment = CategorySelectionDialogFragment.newInstance(emptyGuid())
//                    fragment.setOnCategorySelectionDialogListener(
//                        object : CategorySelectionDialogListener {
//                            override fun onCategorySelected(category: Category?) {
//                                AlertDialog.Builder(requireContext())
//                                    .setTitle(R.string.transactions_change_category_title)
//                                    .setMessage(
//                                        getString(
//                                            R.string.transactions_change_category_message,
//                                            category!!.fullName,
//                                            tracker.selection.size()
//                                        )
//                                    )
//                                    .setNegativeButton(R.string.dialog_cancel, null)
//                                    .setPositiveButton(R.string.transactions_change_category) { _: DialogInterface?, _: Int ->
//                                        val transactionDao = mDatabase.transactionDao
//                                        for (key in tracker.selection) {
//                                            transactionDao[key.getId()]?.let { transaction ->
//                                                changeCategoryTransaction(transaction, category)
//                                                transaction.otherTransactionId?.let {
//                                                    transactionDao[it]?.let { otherTransaction ->
//                                                        changeCategoryTransaction(otherTransaction, category)
//                                                    }
//                                                }
//                                            }
//                                        }
//                                        tracker.clearSelection()
//                                    }
//                                    .show()
//                            }
//
//                            override fun onAccountSelected(account: Account?) {}
//                        }
//                    )
//                    fragment.show(requireActivity().supportFragmentManager, "ChangeCategory")
//                }
//                return true
//            }
//
//            R.id.change_project -> {
//                val fragment = ProjectSelectionDialogFragment.newInstance(emptyGuid())
//                fragment.setOnProjectSelectionDialogListener { project: Project ->
//                    AlertDialog.Builder(requireContext())
//                        .setTitle(R.string.transactions_change_project_title)
//                        .setMessage(
//                            getString(
//                                R.string.transactions_change_project_message,
//                                project.fullName,
//                                tracker.selection.size()
//                            )
//                        )
//                        .setNegativeButton(R.string.dialog_cancel, null)
//                        .setPositiveButton(R.string.transactions_change_project) { _: DialogInterface?, _: Int ->
//                            val transactionDao = mDatabase.transactionDao
//                            for (key in tracker.selection) {
//                                transactionDao[key.getId()]?.let { transaction ->
//                                    changeProjectTransaction(transaction, project)
//                                    transaction.otherTransactionId?.let {
//                                        transactionDao[it]?.let { otherTransaction ->
//                                            changeProjectTransaction(otherTransaction, project)
//                                        }
//                                    }
//                                }
//                            }
//                            tracker.clearSelection()
//                        }
//                        .show()
//                }
//                fragment.show(requireActivity().supportFragmentManager, "ChangeProject")
//
//                return true
//            }
//
//            R.id.remove_location -> {
//                AlertDialog.Builder(requireContext())
//                    .setTitle(R.string.transactions_remove_location_title)
//                    .setMessage(
//                        getString(
//                            R.string.transactions_remove_location_message,
//                            tracker.selection.size()
//                        )
//                    )
//                    .setNegativeButton(R.string.dialog_cancel, null)
//                    .setPositiveButton(R.string.transaction_remove_location) { _: DialogInterface?, _: Int ->
//                        for (key in tracker.selection) {
//                            removeTransactionLocation(key.getId())
//                        }
//                        tracker.clearSelection()
//                    }
//                    .show()
//                return true
//            }
//
////            R.id.show_details -> showAccountDetails()
//
//            R.id.menu_projection -> {
//                lifecycleScope.launch {
//                    mViewModel.accountFlow.take(1).collect {
//                        startActivity(
//                            AccountProjectionActivity.newIntent(
//                                requireContext(),
//                                it.account.id
//                            )
//                        )
//                    }
//                }
//            }
//        }
        return false
    }

    override fun onDestroyView() {
        super.onDestroyView()
        snackbar = null
//        _binding = null
    }

    override fun onDestroy() {
        super.onDestroy()
        transactionEditObserver.unregister()
    }

//    private fun newTransactionClick() {
//        lifecycleScope.launch {
//            mViewModel.accountFlow.take(1).collect {
//                val transactionIntent =
//                    TransactionActivity.newIntentForAccount(requireContext(), it.account.id)
//                startActivity(transactionIntent)
//            }
//        }
//    }

//    private fun showAccountDetails() {
//        lifecycleScope.launch {
//            combine(
//                mViewModel.accountFlow,
//                mViewModel.additionalDetails.filter { it.isNotEmpty() }
//            ) { account, details -> account to details }
//                .take(1)
//                .filter { viewLifecycleOwner.lifecycle.currentState != Lifecycle.State.DESTROYED }
//                .collect { (account, details) ->
//                    AccountDetailsBottomSheetFragment.show(
//                        requireActivity().supportFragmentManager,
//                        account,
//                        details
//                    )
//                }
//        }
//    }

    private val loadStateListener = { loadState: CombinedLoadStates ->
        if (loadState.source.refresh is LoadState.NotLoading)
            adapter.loaded()
//        _binding?.noTransactions?.visibility =
//            if ((loadState.source.refresh is LoadState.NotLoading && loadState.append.endOfPaginationReached && adapter.itemCount < 1))
//                View.VISIBLE
//            else
//                View.GONE
    }

    private fun deleteTransaction(transaction: Transaction): Int {
        val transactionDao = mDatabase.transactionDao
        val oldTransactionNotification = toNotification(mDatabase, transaction)
        GlobalBus.post(TransactionNotificationPair(oldTransactionNotification, null))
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
        return adapter.itemDeleted(transaction)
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
            if (transaction!!.otherTransactionId != null) {
                dao.removeLocation(transaction.otherTransactionId!!)
            }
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

//    private fun updateSelectionMode() {
//        if (_binding == null || !::tracker.isInitialized)
//            return
//
//        val selectionMode = tracker.hasSelection()
//        binding.image.isVisible = !searchActive && !selectionMode
//        binding.toolbar.setNavigationIcon(if (selectionMode) R.drawable.ic_clear_black_24dp else R.drawable.ic_arrow_back_black_24dp)
//        optionsMenu?.findItem(R.id.list_transaction_menu_filter)?.isVisible = !selectionMode
//        optionsMenu?.findItem(R.id.account_details_menu_search)?.isVisible = !selectionMode
//        optionsMenu?.findItem(R.id.account_details_match_balance)?.isVisible = !selectionMode
//        optionsMenu?.findItem(R.id.account_details_menu_edit)?.isVisible = !selectionMode
//        optionsMenu?.findItem(R.id.account_details_menu_delete)?.isVisible = !selectionMode
//        optionsMenu?.findItem(R.id.delete_transaction)?.isVisible = selectionMode
//        optionsMenu?.findItem(R.id.confirm_transaction)?.isVisible = selectionMode
//        optionsMenu?.findItem(R.id.duplicate_transaction)?.isVisible =
//            tracker.selection.size() == 1
//        optionsMenu?.findItem(R.id.schedule_transaction)?.isVisible =
//            tracker.selection.size() == 1
//        optionsMenu?.findItem(R.id.change_receiver)?.isVisible = selectionMode
//        optionsMenu?.findItem(R.id.change_category)?.isVisible = selectionMode
//        optionsMenu?.findItem(R.id.change_project)?.isVisible = selectionMode
//        optionsMenu?.findItem(R.id.remove_location)?.isVisible = selectionMode
//    }

//    private fun createSnackBar(text: String) =
//        Snackbar.make(binding.clayout, text, Snackbar.LENGTH_INDEFINITE)
//            .setAction(R.string.transactions_filter_hide_total_sum) {
//                mViewModel.setFilter(TransactionFilterModeEnum.None)
//                val menuItem =
//                    optionsMenu?.findItem(R.id.account_details_menu_search)
//                menuItem?.collapseActionView()
//            }
//            .addCallback(object : Snackbar.Callback() {
//                var paddingBottom = 0
//
//                override fun onShown(sb: Snackbar) {
//                    if (_binding?.transactionRecyclerView != null) {
//                        paddingBottom =
//                            binding.transactionRecyclerView.paddingBottom
//                        val offset = sb.view.height
//                        binding.transactionRecyclerView.setPadding(
//                            binding.transactionRecyclerView.paddingLeft,
//                            binding.transactionRecyclerView.paddingTop,
//                            binding.transactionRecyclerView.paddingRight,
//                            offset
//                        )
//                    }
//                }
//
//                override fun onDismissed(
//                    transientBottomBar: Snackbar?,
//                    event: Int
//                ) {
//                    if (_binding?.transactionRecyclerView != null)
//                        binding.transactionRecyclerView.setPadding(
//                            binding.transactionRecyclerView.paddingLeft,
//                            binding.transactionRecyclerView.paddingTop,
//                            binding.transactionRecyclerView.paddingRight,
//                            paddingBottom
//                        )
//                }
//            })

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
