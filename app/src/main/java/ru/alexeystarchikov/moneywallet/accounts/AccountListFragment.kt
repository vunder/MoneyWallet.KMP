package ru.alexeystarchikov.moneywallet.accounts

import android.content.DialogInterface
import android.graphics.drawable.Animatable2
import android.graphics.drawable.AnimatedVectorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.view.*
import androidx.activity.result.ActivityResult
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.vectordrawable.graphics.drawable.Animatable2Compat
import androidx.vectordrawable.graphics.drawable.AnimatedVectorDrawableCompat
import com.brandongogetap.stickyheaders.StickyLayoutManager
import com.leinardi.android.speeddial.SpeedDialActionItem
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.OnBackPressed
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.TransactionActivity.Companion.newScheduledIntent
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.dao.pojo.CurrencyWithRate
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountListBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper.ScanQRCodeLifecycleObserver
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper.processScanResult
import ru.alexeystarchikov.moneywallet.helpers.TouchHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAllWidgets
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import javax.inject.Inject

class AccountListFragment : Fragment(), OnBackPressed {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private var mAdapter: AccountAdapter? = null
    private var mGroupsAdapter: AccountsGroupsAdapter? = null
    private var mOptionsMenu: Menu? = null
    private var mViewGroups = false
    private lateinit var observer: ScanQRCodeLifecycleObserver
    private var _binding: FragmentAccountListBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
        val preferences = PreferenceManager.getDefaultSharedPreferences(activity)
        mViewGroups = preferences.getBoolean(PreferencesHelper.VIEW_GROUPS_OF_ACCOUNTS, false)
        observer = ScanQRCodeLifecycleObserver(
            requireActivity().activityResultRegistry
        ) { result: ActivityResult ->
            processScanResult(
                requireActivity(),
                result.resultCode,
                result.data
            )
        }
        lifecycle.addObserver(observer)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        setHasOptionsMenu(true)
        // Inflate the layout for this fragment
        _binding = FragmentAccountListBinding.inflate(inflater, container, false)

        mAdapter = AccountAdapter(mDatabase, ::callAccountMenu).apply {
            val helper = TouchHelper(this)
            this.touchHelper = ItemTouchHelper(helper).apply {
                attachToRecyclerView(binding.accountRecyclerView)
            }
        }

        mGroupsAdapter = AccountsGroupsAdapter(mDatabase, ::callAccountMenu)
        if (mViewGroups) {
            val layoutManager = StickyLayoutManager(context, mGroupsAdapter)
            layoutManager.elevateHeaders(true)
            binding.accountRecyclerView.layoutManager = layoutManager
            binding.accountRecyclerView.adapter = mGroupsAdapter
        } else {
            binding.accountRecyclerView.layoutManager = LinearLayoutManager(context)
            binding.accountRecyclerView.adapter = mAdapter
        }

        binding.buttonAdd.inflate(R.menu.menu_accounts_add_action)
        binding.buttonAdd.setOnActionSelectedListener { actionItem: SpeedDialActionItem ->
            if (!mDatabase.accountDao.hasItems() && actionItem.id != R.id.add_account && actionItem.id != R.id.add_account_group) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.transaction_create_title)
                    .setMessage(R.string.transaction_cannot_create_without_accounts)
                    .setPositiveButton(R.string.dialog_ok, null)
                    .show()
                return@setOnActionSelectedListener false
            }
            when (actionItem.id) {
                R.id.add_account -> {
                    val accountEditIntent = AccountEditActivity.newIntent(context)
                    startActivity(accountEditIntent)
                }
                R.id.add_account_group -> {
                    val accountGroupEditIntent = AccountGroupEditActivity.newIntent(context)
                    startActivity(accountGroupEditIntent)
                }
                R.id.add_transaction -> {
                    val transactionIntent = TransactionActivity.newIntent(context)
                    startActivity(transactionIntent)
                }
                R.id.add_scheduled_transaction -> {
                    val scheduledTransactionIntent = newScheduledIntent(context, 0)
                    startActivity(scheduledTransactionIntent)
                }
                R.id.scan_qrcode -> observer.scan()
            }
            false
        }

        updateList()

        return binding.root
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_account_list, menu)
        mOptionsMenu = menu
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        val showClosedAccounts =
            preferences.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)
        menu.findItem(R.id.menu_account_list_show_all).isVisible = !showClosedAccounts
        menu.findItem(R.id.menu_account_list_show_only_open).isVisible = showClosedAccounts
        if (mViewGroups) {
            switchOptionsToGroups()
        } else {
            switchOptionsToAccounts()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (context == null) return super.onOptionsItemSelected(item)
        when (item.itemId) {
            R.id.menu_account_list_add -> {
                if (mOptionsMenu!!.findItem(R.id.menu_account_view_mode).title.toString() == getString(
                        R.string.account_group_view_groups
                    )
                ) {
                    val accountEditIntent = AccountEditActivity.newIntent(context)
                    startActivity(accountEditIntent)
                } else {
                    val accountGroupEditIntent = AccountGroupEditActivity.newIntent(context)
                    startActivity(accountGroupEditIntent)
                }
                return true
            }
            R.id.menu_account_view_mode -> {
                val icon = item.icon
                if (icon is AnimatedVectorDrawableCompat) {
                    icon.clearAnimationCallbacks()
                    icon.start()
                    if (item.title.toString() == getString(R.string.account_group_view_groups)) {
                        //Switched to groups view
                        icon.registerAnimationCallback(object :
                            Animatable2Compat.AnimationCallback() {
                            override fun onAnimationEnd(drawable: Drawable) {
                                switchToGroups()
                            }
                        })
                    } else {
                        //Switched to accounts view
                        icon.registerAnimationCallback(object :
                            Animatable2Compat.AnimationCallback() {
                            override fun onAnimationEnd(drawable: Drawable) {
                                switchToAccounts()
                            }
                        })
                    }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val drawableIcon = icon as AnimatedVectorDrawable
                    drawableIcon.start()
                    if (item.title.toString() == getString(R.string.account_group_view_groups)) {
                        //Switched to groups view
                        drawableIcon.registerAnimationCallback(object :
                            Animatable2.AnimationCallback() {
                            override fun onAnimationEnd(drawable: Drawable) {
                                switchToGroups()
                            }
                        })
                    } else {
                        //Switched to accounts view
                        drawableIcon.registerAnimationCallback(object :
                            Animatable2.AnimationCallback() {
                            override fun onAnimationEnd(drawable: Drawable) {
                                switchToAccounts()
                            }
                        })
                    }
                } else {
                    if (item.title.toString() == getString(R.string.account_group_view_groups)) {
                        //Switched to groups view
                        switchToGroups()
                    } else {
                        //Switched to accounts view
                        switchToAccounts()
                    }
                }
                return true
            }
            R.id.menu_account_list_show_all -> {
                mOptionsMenu?.findItem(R.id.menu_account_list_show_all)?.isVisible = false
                mOptionsMenu?.findItem(R.id.menu_account_list_show_only_open)?.isVisible = true
                PreferenceManager.getDefaultSharedPreferences(context)
                    .edit()
                    .putBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)
                    .apply()
                updateList()
                return true
            }
            R.id.menu_account_list_show_only_open -> {
                mOptionsMenu?.findItem(R.id.menu_account_list_show_all)?.isVisible = true
                mOptionsMenu?.findItem(R.id.menu_account_list_show_only_open)?.isVisible = false
                PreferenceManager.getDefaultSharedPreferences(context)
                    .edit()
                    .putBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, false)
                    .apply()
                updateList()
                return true
            }
            R.id.menu_account_list_reorder -> {
                mAdapter?.reorderMode = true
                item.isEnabled = false
                binding.buttonAdd.visibility = View.GONE
                binding.accountListReorderApply.visibility = View.VISIBLE
                binding.accountListReorderApply.setOnClickListener { reorderAccount(true) }
                mOptionsMenu?.findItem(R.id.menu_account_view_mode)?.isEnabled = false
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun updateList() {
        if (context == null) return

        lifecycleScope.launch {
            mDatabase.accountDao.allWithCurrency
                .map { it.toMutableList() }
                .collect {
                    PreferencesHelper.reorderAccountList(it, context)
                    mAdapter?.setItems(it)
                }
        }
        lifecycleScope.launch {
            val preserveDecimals = PreferencesHelper.getPreserveDecimals(requireContext())
            combine(
                mDatabase.accountDao.groupsWithDetails,
                mDatabase.currencyDao.observeAll(),
                mDatabase.currencyRateDao.latestRates()
            ) { groups, currencies, rates ->
                val currenciesWithDetails = currencies.map {
                    it.setPreserveDecimals(preserveDecimals)
                    CurrencyWithRate().apply {
                        currency = it
                        rate = rates.firstOrNull { rate -> rate.parentCurrencyId == it.id }?.rate
                            ?: 1.0
                    }
                }

                Pair(groups, currenciesWithDetails)
            }.collect { pair ->
                mGroupsAdapter?.setItems(pair.first, pair.second)
                binding.noAccountGroups.visibility =
                    if (mViewGroups && pair.first.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun switchToGroups() {
        mViewGroups = true
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        preferences.edit().putBoolean(PreferencesHelper.VIEW_GROUPS_OF_ACCOUNTS, mViewGroups)
            .apply()
        //Changing layout and adapter
        val layoutManager = StickyLayoutManager(context, mGroupsAdapter)
        layoutManager.elevateHeaders(true)
        binding.accountRecyclerView.layoutManager = layoutManager
        binding.accountRecyclerView.adapter = mGroupsAdapter
        binding.noAccountGroups.visibility =
            if (mGroupsAdapter?.itemCount == 0) View.VISIBLE else View.GONE
        //Options
        switchOptionsToGroups()
    }

    private fun switchOptionsToGroups() {
        mOptionsMenu?.findItem(R.id.menu_account_list_add)
            ?.setTitle(R.string.account_group_create_title)
        mOptionsMenu?.findItem(R.id.menu_account_list_reorder)?.isEnabled = false
        mOptionsMenu?.findItem(R.id.menu_account_list_show_only_open)?.isEnabled = false
        mOptionsMenu?.findItem(R.id.menu_account_view_mode)?.apply {
            setIcon(R.drawable.ic_anim_list_folder)
            setTitle(R.string.account_group_view_accounts)
        }
    }

    private fun switchToAccounts() {
        mViewGroups = false
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        preferences.edit().putBoolean(PreferencesHelper.VIEW_GROUPS_OF_ACCOUNTS, mViewGroups)
            .apply()
        //Changing layout and adapter
        binding.accountRecyclerView.layoutManager = LinearLayoutManager(context)
        binding.accountRecyclerView.adapter = mAdapter
        binding.noAccountGroups.visibility = View.GONE
        //Options
        switchOptionsToAccounts()
    }

    private fun switchOptionsToAccounts() {
        mOptionsMenu?.findItem(R.id.menu_account_list_add)
            ?.setTitle(R.string.account_edit_create_account)
        mOptionsMenu?.findItem(R.id.menu_account_list_reorder)?.isEnabled = true
        mOptionsMenu?.findItem(R.id.menu_account_list_show_only_open)?.isEnabled = true
        mOptionsMenu?.findItem(R.id.menu_account_view_mode)?.apply {
            setIcon(R.drawable.ic_anim_folder_list)
            setTitle(R.string.account_group_view_groups)
        }
    }

    private fun reorderAccount(apply: Boolean) {
        mOptionsMenu?.findItem(R.id.menu_account_view_mode)?.isEnabled = true
        if (apply) {
            PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putString(
                    PreferencesHelper.ACCOUNTS_ORDER,
                    mAdapter!!.mAccounts.joinToString(",") { it.account.id.toString() })
                .apply()
        }
        mAdapter?.reorderMode = false
        mOptionsMenu?.findItem(R.id.menu_account_list_reorder)?.isEnabled = true
        binding.accountListReorderApply.setOnClickListener(null)
        binding.accountListReorderApply.visibility = View.GONE
        binding.buttonAdd.visibility = View.VISIBLE
        updateList()
    }

//    override fun onContextItemSelected(item: MenuItem): Boolean {
//        val position: Int
//        val account: Account?
//        try {
//            if (mViewGroups) {
//                position = mGroupsAdapter!!.position
//                if (position < 0 || position >= mAdapter!!.itemCount) return super.onContextItemSelected(
//                    item
//                )
//                account = mGroupsAdapter!!.getAccount(position)
//            } else {
//                position = mAdapter!!.position
//                if (position < 0 || position >= mAdapter!!.itemCount) return super.onContextItemSelected(
//                    item
//                )
//                account = mAdapter!!.mAccounts[position].account
//            }
//        } catch (e: Exception) {
//            Log.d(TAG, e.localizedMessage, e)
//            return super.onContextItemSelected(item)
//        }
//        when (item.itemId) {
//            R.id.account_item_menu_edit -> {
//                val accountEditIntent = AccountEditActivity.newIntent(context, account!!.id)
//                startActivity(accountEditIntent)
//                return true
//            }
//            R.id.account_item_menu_delete -> {
//                AlertDialog.Builder(requireContext())
//                    .setTitle(R.string.account_delete_title)
//                    .setPositiveButton(R.string.account_delete_button_yes) { _: DialogInterface?, _: Int ->
//                        val ids = mDatabase.accountDao.getRelatedAccounts(account!!.id)
//                        mDatabase.accountDao.remove(account)
//                        val invalidAccounts = ids
//                            .map {
//                                mDatabase.accountDao[it]?.let { otherAccount ->
//                                    otherAccount.balance =
//                                        mDatabase.accountDao.getBalance(otherAccount.id)
//                                    mDatabase.accountDao.update(otherAccount)
//                                    return@map otherAccount
//                                }
//                            }
//                            .filterNotNull()
//                        if (invalidAccounts.isNotEmpty()) {
//                            DatabaseMaintenanceWorker.runManually(requireContext())
//                        }
//                        //Clearing "Review" data
//                        PreferencesHelper.resetDashboard(activity)
//                        updateAllWidgets(activity)
//                    }
//                    .setNegativeButton(R.string.dialog_cancel, null)
//                    .setCancelable(true)
//                    .setMessage(
//                        String.format(
//                            getString(R.string.account_delete_message),
//                            account!!.name
//                        )
//                    )
//                    .show()
//                return true
//            }
//        }
//        return super.onContextItemSelected(item)
//    }

    override fun onBackPressed(): Boolean {
        if (binding.accountListReorderApply.visibility == View.VISIBLE) {
            reorderAccount(false)
            return false
        }
        return true
    }

    private fun callAccountMenu(account: AccountWithCurrency) {
        requireActivity().supportFragmentManager.let {
            AccountMenuBottomSheetFragment.newInstance(account).apply {
                onEditAccount = { editAccount(it) }
                onDeleteAccount = { deleteAccount(it) }
                show(it, tag)
            }
        }
    }

    private fun editAccount(account: Account) {
        val accountEditIntent = AccountEditActivity.newIntent(context, account.id)
        startActivity(accountEditIntent)
    }

    private fun deleteAccount(account: Account) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.account_delete_title)
            .setPositiveButton(R.string.account_delete_button_yes) { _: DialogInterface?, _: Int ->
                val ids = mDatabase.accountDao.getRelatedAccounts(account.id)
                mDatabase.accountDao.remove(account)
                val invalidAccounts = ids
                    .map {
                        mDatabase.accountDao[it]?.let { otherAccount ->
                            otherAccount.balance =
                                mDatabase.accountDao.getBalance(otherAccount.id)
                            mDatabase.accountDao.update(otherAccount)
                            return@map otherAccount
                        }
                    }
                    .filterNotNull()
                if (invalidAccounts.isNotEmpty()) {
                    DatabaseMaintenanceWorker.runManually(requireContext())
                }
                //Clearing "Review" data
                PreferencesHelper.resetDashboard(activity)
                updateAllWidgets(activity)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .setCancelable(true)
            .setMessage(
                String.format(
                    getString(R.string.account_delete_message),
                    account.name
                )
            )
            .show()
    }

    companion object {
        fun newInstance(): AccountListFragment =
            AccountListFragment().apply {
                arguments = Bundle()
            }
    }
}
