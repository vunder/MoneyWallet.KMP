package ru.alexeystarchikov.moneywallet.main_screen.accounts

import android.annotation.SuppressLint
import android.graphics.drawable.Animatable2
import android.graphics.drawable.AnimatedVectorDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.view.menu.MenuItemImpl
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityOptionsCompat
import androidx.core.view.MenuProvider
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.vectordrawable.graphics.drawable.Animatable2Compat
import androidx.vectordrawable.graphics.drawable.AnimatedVectorDrawableCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.AccountDetailsActivity
import ru.alexeystarchikov.moneywallet.accounts.AccountEditActivity
import ru.alexeystarchikov.moneywallet.accounts.AccountProjectionActivity
import ru.alexeystarchikov.moneywallet.accounts.groups.AccountGroupEditActivity
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.AccountDetailsBottomSheet
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.AccountMenuBottomSheet
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.AccountsListScreen
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.DeleteAccountDialog
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReorderItemsDialog
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import javax.inject.Inject

@AndroidEntryPoint
class AccountListFragment : ComposableFragmentBase(), MenuProvider {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    private val viewModel: AccountListViewModel by activityViewModels()

    private var mOptionsMenu: Menu? = null

    private var _reorder by mutableStateOf(false)

//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//
//        requireActivity().onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
//    }

//    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
//        override fun handleOnBackPressed() {
//            if (binding.accountListReorderApply.visibility == View.VISIBLE) {
//                reorderAccount(false)
//            } else {
//                this.remove()
//                activity?.onBackPressedDispatcher?.onBackPressed()
//            }
//        }
//    }

    @Composable
    override fun ComposableContent() {
        val accounts by viewModel.accounts.collectAsState(initial = persistentListOf())

        if (_reorder) {
            ReorderItemsDialog(
                items = accounts.map { it.id to it.name },
                onDismiss = { _reorder = false },
                onConfirm = {
                    _reorder = false
                    viewModel.setAccountsOrder(it)
                }
            )
        }

        val localContext = LocalContext.current
        var selectedAccount by remember { mutableStateOf<AccountUiModel?>(null) }
        var account2Delete by remember { mutableStateOf<AccountUiModel?>(null) }
        var accountDetails by remember { mutableStateOf<AccountUiModel?>(null) }
        if (selectedAccount != null) {
            AccountMenuBottomSheet(
                item = selectedAccount!!,
                onDismiss = { selectedAccount = null },
                onProjectionClick = {
                    localContext.startActivity(
                        AccountProjectionActivity.newIntent(
                            localContext,
                            selectedAccount!!.id
                        )
                    )
                    selectedAccount = null
                },
                onEditClick = {
                    localContext.startActivity(
                        AccountEditActivity.newIntent(
                            localContext,
                            selectedAccount!!.id,
                            selectedAccount!!.type
                        )
                    )
                    selectedAccount = null
                },
                onDeleteClick = {
                    account2Delete = selectedAccount
                    selectedAccount = null
                },
                onDetailsClick = {
                    accountDetails = selectedAccount
                    selectedAccount = null
                }
            )
        }
        if (account2Delete != null) {
            DeleteAccountDialog(
                accountName = account2Delete!!.name,
                onDismiss = { account2Delete = null },
                onConfirm = {
                    viewModel.deleteAccount(account2Delete!!.id, localContext)
                    account2Delete = null
                }
            )
        }
        if (accountDetails != null) {
            AccountDetailsBottomSheet(
                item = accountDetails!!,
                onDismiss = { accountDetails = null }
            )
        }

        AccountsListScreen(
            accounts = accounts,
            onClick = { id, type ->
                viewModel.setAccountId(id)
                val intent = AccountDetailsActivity.newIntent(requireContext(), id, type)
                requireContext().startActivity(intent)
            },
            onLongClick = { selectedAccount = it }
        )
    }

//    override fun onCreateView(
//        inflater: LayoutInflater, container: ViewGroup?,
//        savedInstanceState: Bundle?
//    ): View {
//        // Inflate the layout for this fragment
//        _binding = FragmentAccountListBinding.inflate(inflater, container, false)
//
//        val helper = TouchHelper(mAdapter)
//        mAdapter.touchHelper = ItemTouchHelper(helper).apply {
//            attachToRecyclerView(binding.accountRecyclerView)
//        }
//
//        binding.buttonAdd.setOnClickListener {
//            if (preferenceAccessor.showAccountGroups) {
//                val accountGroupEditIntent = AccountGroupEditActivity.newIntent(context)
//                startActivity(accountGroupEditIntent)
//            } else {
//                val accountEditIntent = AccountEditActivity.newIntent(context)
//                startActivity(accountEditIntent)
//            }
//        }
//
//        return binding.root
//    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

//        lifecycleScope.launch {
//            preferenceAccessor.showAccountGroupsFlow.collect {
//                if (it) {
//                    binding.accountRecyclerView.layoutManager =
//                        StickyLayoutManager(context, mGroupsAdapter).apply {
//                            elevateHeaders(true)
//                        }
//                    binding.accountRecyclerView.adapter = mGroupsAdapter
//                    binding.noAccountGroups.visibility =
//                        if (mGroupsAdapter.itemCount == 0) View.VISIBLE else View.GONE
//                } else {
//                    binding.accountRecyclerView.layoutManager = LinearLayoutManager(context)
//                    binding.accountRecyclerView.adapter = mAdapter
//                    binding.noAccountGroups.visibility = View.GONE
//                }
//            }
//        }
//
//        lifecycleScope.launch {
//            preferenceAccessor.showClosedAccountsFlow.collect {
//                mOptionsMenu?.findItem(R.id.menu_account_list_show_all)?.isVisible = !it
//                mOptionsMenu?.findItem(R.id.menu_account_list_show_only_open)?.isVisible = it
//            }
//        }
//
//        lifecycleScope.launch {
//            val preserveDecimals = preferenceAccessor.preserveDecimals
//            merge(flowOf("Account"), mNotificationsFlow)
//                .flatMapLatest { viewModel.accountGroups }
//                .onEach {
//                    it.second.forEach { c ->
//                        c.currency.setPreserveDecimals(preserveDecimals)
//                    }
//                }
//                .collect { (accounts, currencies) ->
//                    mGroupsAdapter.setItems(accounts, currencies)
//                    binding.noAccountGroups.visibility =
//                        if (accounts.isEmpty()) View.VISIBLE else View.GONE
//                }
//        }

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_account_list, menu)
        mOptionsMenu = menu

        lifecycleScope.launch {
            preferenceAccessor.showAccountGroupsFlow.collect {
                if (it) {
                    switchOptionsToGroups()
                } else {
                    switchOptionsToAccounts()
                }
            }
        }
        lifecycleScope.launch {
            preferenceAccessor.showClosedAccountsFlow.collect {
                mOptionsMenu?.findItem(R.id.menu_account_list_show_all)?.isVisible = !it
                mOptionsMenu?.findItem(R.id.menu_account_list_show_only_open)?.isVisible = it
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
                PreferencesHelper.setShowHiddenAccounts(requireContext(), true)
                viewModel.setShowClosedAccounts(true)
                return true
            }

            R.id.menu_account_list_show_only_open -> {
                PreferencesHelper.setShowHiddenAccounts(requireContext(), false)
                viewModel.setShowClosedAccounts(false)
                return true
            }

            R.id.menu_account_list_reorder -> {
                _reorder = true
                return true
            }
        }
        return false
    }

//    override fun onDestroyView() {
//        super.onDestroyView()
//        _binding = null
//    }

    private fun switchToGroups() {
        PreferencesHelper.setShowGroupOfAccounts(requireContext(), true)
        viewModel.setViewGroups(true)

        //Options
        switchOptionsToGroups()
    }

    private fun switchToAccounts() {
        PreferencesHelper.setShowGroupOfAccounts(requireContext(), false)
        viewModel.setViewGroups(false)

        //Options
        switchOptionsToAccounts()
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
