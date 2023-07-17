package ru.alexeystarchikov.moneywallet.accounts

import android.annotation.SuppressLint
import android.content.DialogInterface
import android.graphics.drawable.Animatable2
import android.graphics.drawable.AnimatedVectorDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.*
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.view.menu.MenuItemImpl
import androidx.core.app.ActivityOptionsCompat
import androidx.core.content.edit
import androidx.core.view.MenuProvider
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.vectordrawable.graphics.drawable.Animatable2Compat
import androidx.vectordrawable.graphics.drawable.AnimatedVectorDrawableCompat
import com.brandongogetap.stickyheaders.StickyLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountListBinding
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAllWidgets
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import javax.inject.Inject

@AndroidEntryPoint
class AccountListFragment : FragmentBase(), MenuProvider {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase
    private val viewModel: AccountListViewModel by activityViewModels()

    private var mAdapter = AccountAdapter(::accountClick, ::callAccountMenu)
    private var mGroupsAdapter = AccountsGroupsAdapter(
        ::accountClick,
        ::callAccountMenu,
        ::editGroup,
        ::deleteGroup
    )
    private var mOptionsMenu: Menu? = null

    private var _binding: FragmentAccountListBinding? = null
    private val binding get() = _binding!!

    private val mEventsReceiver = EventsReceiver()
    private val mNotificationsFlow = MutableSharedFlow<String>(1)
    private var mDataJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val preferences = PreferenceManager.getDefaultSharedPreferences(requireActivity())
        viewModel.setViewGroups(
            preferences.getBoolean(
                PreferencesHelper.VIEW_GROUPS_OF_ACCOUNTS,
                false
            )
        )

        requireActivity().onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (binding.accountListReorderApply.visibility == View.VISIBLE) {
                reorderAccount(false)
            } else {
                this.remove()
                activity?.onBackPressedDispatcher?.onBackPressed()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentAccountListBinding.inflate(inflater, container, false)

        val helper = TouchHelper(mAdapter)
        mAdapter.touchHelper = ItemTouchHelper(helper).apply {
            attachToRecyclerView(binding.accountRecyclerView)
        }

        binding.buttonAdd.setOnClickListener {
            if (!mDatabase.accountDao.hasItems()) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.transaction_create_title)
                    .setMessage(R.string.transaction_cannot_create_without_accounts)
                    .setPositiveButton(R.string.dialog_ok, null)
                    .show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                viewModel.viewGroups.take(1).collect {
                    if (it) {
                        val accountGroupEditIntent = AccountGroupEditActivity.newIntent(context)
                        startActivity(accountGroupEditIntent)
                    } else {
                        val accountEditIntent = AccountEditActivity.newIntent(context)
                        startActivity(accountEditIntent)
                    }
                }
            }
        }

//        updateList()

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mEventsReceiver
//            .bindLifecycle(this)
            .subscribe<SyncNotification> {
                if (it.tableName == "Account")
                    mNotificationsFlow.emit(it.tableName)
            }

        lifecycleScope.launch {
            viewModel.viewGroups.collect {
                if (it) {
                    binding.accountRecyclerView.layoutManager =
                        StickyLayoutManager(context, mGroupsAdapter).apply {
                            elevateHeaders(true)
                        }
                    binding.accountRecyclerView.adapter = mGroupsAdapter
                    binding.noAccountGroups.visibility = View.GONE
                } else {
                    binding.accountRecyclerView.layoutManager = LinearLayoutManager(context)
                    binding.accountRecyclerView.adapter = mAdapter
//                    binding.noAccountGroups.visibility =
//                        if (mGroupsAdapter.itemCount == 0) View.VISIBLE else View.GONE
                }
            }
        }

        lifecycleScope.launch {
            merge(flowOf("Account"), mNotificationsFlow)
                .flatMapLatest {
                    viewModel.accounts.map { it.toMutableList() }
                }
                .filter { context != null }
                .map {
                    PreferencesHelper.reorderAccounts(it, requireContext())
                    it
                }
                .map {
                    val showClosedAccounts =
                        PreferencesHelper.getShowHiddenAccounts(requireContext())
                    it.filter { it.account.isOpen || showClosedAccounts }
                }
                .collect { mAdapter.setItems(it) }
        }

        lifecycleScope.launch {
            val preserveDecimals =
                PreferencesHelper.getPreserveDecimals(requireContext())
            merge(flowOf("Account"), mNotificationsFlow)
                .flatMapLatest { viewModel.accountGroups }
                .onEach {
                    it.second.forEach { c ->
                        c.currency.setPreserveDecimals(preserveDecimals)
                    }
                }
                .collect { (accounts, currencies) ->
                    mGroupsAdapter.setItems(accounts, currencies)
                    binding.noAccountGroups.visibility =
                        if (accounts.isEmpty()) View.VISIBLE else View.GONE
                }
        }

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_account_list, menu)
        mOptionsMenu = menu
        val showClosedAccounts = PreferencesHelper.getShowHiddenAccounts(requireContext())
        menu.findItem(R.id.menu_account_list_show_all).isVisible = !showClosedAccounts
        menu.findItem(R.id.menu_account_list_show_only_open).isVisible = showClosedAccounts

        lifecycleScope.launch {
            viewModel.viewGroups.collect {
                if (it) {
                    switchOptionsToGroups()
                } else {
                    switchOptionsToAccounts()
                }
            }
        }
    }

    @SuppressLint("RestrictedApi")
    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.menu_account_view_mode -> {
                val icon = menuItem.icon
                if (menuItem !is MenuItemImpl || !menuItem.isActionButton) {
                    if (menuItem.title.toString() == getString(R.string.account_group_view_groups)) {
                        //Switched to groups view
                        switchToGroups()
                    } else {
                        //Switched to accounts view
                        switchToAccounts()
                    }
                } else if (icon is AnimatedVectorDrawableCompat) {
                    icon.clearAnimationCallbacks()
                    icon.start()
                    if (menuItem.title.toString() == getString(R.string.account_group_view_groups)) {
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
                } else {
                    val drawableIcon = icon as AnimatedVectorDrawable
                    drawableIcon.start()
                    if (menuItem.title.toString() == getString(R.string.account_group_view_groups)) {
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
                }
                return true
            }

            R.id.menu_account_list_show_all -> {
                mOptionsMenu?.findItem(R.id.menu_account_list_show_all)?.isVisible = false
                mOptionsMenu?.findItem(R.id.menu_account_list_show_only_open)?.isVisible =
                    true
                PreferenceManager.getDefaultSharedPreferences(requireContext()).edit {
                    putBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)
                }
                updateList()
                return true
            }

            R.id.menu_account_list_show_only_open -> {
                mOptionsMenu?.findItem(R.id.menu_account_list_show_all)?.isVisible = true
                mOptionsMenu?.findItem(R.id.menu_account_list_show_only_open)?.isVisible =
                    false
                PreferenceManager.getDefaultSharedPreferences(requireContext()).edit {
                    putBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, false)
                }
                updateList()
                return true
            }

            R.id.menu_account_list_reorder -> {
                mAdapter.reorderMode = true
                menuItem.isEnabled = false
                binding.buttonAdd.visibility = View.GONE
                binding.accountListReorderApply.visibility = View.VISIBLE
                binding.accountListReorderApply.setOnClickListener { reorderAccount(true) }
                mOptionsMenu?.findItem(R.id.menu_account_view_mode)?.isEnabled = false
                return true
            }
        }
        return false
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun updateList() {
        mDataJob?.cancel()
//        mDataJob = lifecycleScope.launch {
//            if (!mViewGroups)
//                launch {
//                    merge(flowOf("Account"), mNotificationsFlow)
//                        .flatMapLatest {
//                            viewModel.accounts.map { it.toMutableList() }
//                        }
//                        .filter { context != null }
//                        .map {
//                            PreferencesHelper.reorderAccounts(it, requireContext())
//                            it
//                        }
//                        .map {
//                            val showClosedAccounts =
//                                PreferencesHelper.getShowHiddenAccounts(requireContext())
//                            it.filter { it.account.isOpen || showClosedAccounts }
//                        }
//                        .collect { mAdapter?.setItems(it) }
//                }
//
//            if (mViewGroups)
//                launch {
//                    val preserveDecimals =
//                        PreferencesHelper.getPreserveDecimals(requireContext())
//                    merge(flowOf("Account"), mNotificationsFlow)
//                        .flatMapLatest { viewModel.accountGroups }
//                        .onEach {
//                            it.second.forEach { c ->
//                                c.currency.setPreserveDecimals(preserveDecimals)
//                            }
//                        }
//                        .collect { (accounts, currencies) ->
//                            mGroupsAdapter.setItems(accounts, currencies)
//                            binding.noAccountGroups.visibility =
//                                if (accounts.isEmpty()) View.VISIBLE else View.GONE
//                        }
//                }
//        }
    }

    private fun switchToGroups() {
        PreferenceManager.getDefaultSharedPreferences(requireContext()).edit {
            putBoolean(PreferencesHelper.VIEW_GROUPS_OF_ACCOUNTS, true)
        }
        viewModel.setViewGroups(true)

        //Options
        switchOptionsToGroups()
//        updateList()
    }

    private fun switchToAccounts() {
        PreferenceManager.getDefaultSharedPreferences(requireContext()).edit {
            putBoolean(PreferencesHelper.VIEW_GROUPS_OF_ACCOUNTS, false)
        }
        viewModel.setViewGroups(false)

        //Options
        switchOptionsToAccounts()
//        updateList()
    }

    private fun switchOptionsToAccounts() {
        mOptionsMenu?.findItem(R.id.menu_account_list_reorder)?.isEnabled = true
        mOptionsMenu?.findItem(R.id.menu_account_list_show_only_open)?.isEnabled = true
        mOptionsMenu?.findItem(R.id.menu_account_view_mode)?.apply {
            setIcon(R.drawable.ic_anim_folder_list)
            setTitle(R.string.account_group_view_groups)
        }
    }

    private fun switchOptionsToGroups() {
        mOptionsMenu?.findItem(R.id.menu_account_list_reorder)?.isEnabled = false
        mOptionsMenu?.findItem(R.id.menu_account_list_show_only_open)?.isEnabled = false
        mOptionsMenu?.findItem(R.id.menu_account_view_mode)?.apply {
            setIcon(R.drawable.ic_anim_list_folder)
            setTitle(R.string.account_group_view_accounts)
        }
    }

    private fun reorderAccount(apply: Boolean) {
        mOptionsMenu?.findItem(R.id.menu_account_view_mode)?.isEnabled = true
        if (apply) {
            PreferenceManager.getDefaultSharedPreferences(requireContext()).edit {
                putString(
                    PreferencesHelper.ACCOUNTS_ORDER,
                    mAdapter.mAccounts.joinToString(",") { it.account.id.asString() })
            }
        }
        mAdapter.reorderMode = false
        mOptionsMenu?.findItem(R.id.menu_account_list_reorder)?.isEnabled = true
        binding.accountListReorderApply.setOnClickListener(null)
        binding.accountListReorderApply.visibility = View.GONE
        binding.buttonAdd.visibility = View.VISIBLE
        updateList()
    }

    private fun accountClick(view: View, account: AccountWithCurrency) {
        //updating last used account
        PreferenceManager.getDefaultSharedPreferences(requireContext())
            .edit { putUUID(PreferencesHelper.LAST_USED_ACCOUNT_ID, account.account.id) }
        //launching account details
        val intent = AccountDetailsActivity.newIntent(
            requireContext(),
            account.account.id,
            account.account.type
        )
        // defining transition animation
//        val activityOptions = ActivityOptionsCompat.makeSceneTransitionAnimation(
//            requireActivity(),
//            androidx.core.util.Pair(view.findViewById(R.id.account_image), "image"),
//            androidx.core.util.Pair(view.findViewById(R.id.account_name), "name"),
//            androidx.core.util.Pair(view.findViewById(R.id.account_balance), "balance"),
//        )
        requireContext().startActivity(intent)//, activityOptions.toBundle())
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
        val accountEditIntent =
            AccountEditActivity.newIntent(context, account.id, account.type)
        startActivity(accountEditIntent)
    }

    private fun deleteAccount(account: Account) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.account_delete_title)
            .setPositiveButton(R.string.account_delete_button_yes) { _: DialogInterface?, _: Int ->
                val ids = mDatabase.accountDao.getRelatedAccounts(account.id)
                mDatabase.accountDao.remove(account)
                GlobalBus.post(DataChangeNotification("Account", account))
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
                PreferencesHelper.resetDashboard(requireContext())
                updateAllWidgets(requireContext())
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

    private fun editGroup(view: View, group: AccountsGroup) {
        val accountGroupEditIntent =
            AccountGroupEditActivity.newIntent(requireContext(), group.id)
        val activityOptions = ActivityOptionsCompat.makeSceneTransitionAnimation(
            requireActivity(),
            androidx.core.util.Pair(
                view.findViewById(R.id.accounts_group_title),
                "group_name"
            ),
//            androidx.core.util.Pair(view.findViewById(R.id.accounts_group_title), "accounts"),
        )
        requireContext().startActivity(accountGroupEditIntent, activityOptions.toBundle())
    }

    private fun deleteGroup(group: AccountsGroup) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.account_group_delete_title)
            .setMessage(
                requireContext().getString(
                    R.string.account_group_delete_message,
                    group.name
                )
            )
            .setCancelable(true)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.account_group_delete_button_yes) { _, _ ->
                mDatabase.accountDao.remove(group)
                GlobalBus.post(DataChangeNotification("AccountsGroup", group))
            }
            .show()
    }

    companion object {
        fun newInstance(): AccountListFragment =
            AccountListFragment().apply {
                arguments = Bundle()
            }
    }
}
