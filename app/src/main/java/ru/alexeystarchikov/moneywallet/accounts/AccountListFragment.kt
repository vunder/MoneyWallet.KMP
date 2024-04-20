package ru.alexeystarchikov.moneywallet.accounts

import android.annotation.SuppressLint
import android.content.DialogInterface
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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.core.content.edit
import androidx.core.view.MenuProvider
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.vectordrawable.graphics.drawable.Animatable2Compat
import androidx.vectordrawable.graphics.drawable.AnimatedVectorDrawableCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.groups.AccountGroupEditActivity
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAllWidgets
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.AccountsListScreen
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@AndroidEntryPoint
class AccountListFragment : ComposableFragmentBase(), MenuProvider {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    private val viewModel: AccountListViewModel by activityViewModels()

    private var mAdapter = AccountAdapter(::accountClick, ::callAccountMenu)
    private var mGroupsAdapter = AccountsGroupsAdapter(
        ::accountClick,
        ::callAccountMenu,
        ::editGroup,
        ::deleteGroup
    )
    private var mOptionsMenu: Menu? = null

    private var _reorder by mutableStateOf(false)

//    private var _binding: FragmentAccountListBinding? = null
//    private val binding get() = _binding!!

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

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    override fun ComposableContent() {
        val accounts by viewModel.accounts.collectAsState(initial = persistentListOf())

        if (_reorder) {
            val accountsList = remember { mutableStateListOf(*accounts.toTypedArray()) }
            AlertDialog(
                onDismissRequest = { _reorder = false },
                title = { Text(stringResource(id = R.string.account_list_reorder)) },
                text = {
                    val reorderState = rememberReorderableLazyListState({ from, to ->
                        accountsList.add(to.index, accountsList.removeAt(from.index))
                    })

                    LazyColumn(
                        state = reorderState.listState,
                        modifier = Modifier.reorderable(reorderState)
                    ) {
                        items(items = accountsList, key = { it.id }) {
                            ReorderableItem(reorderState, key = it.id) { isDragging ->
                                val elevation =
                                    animateDpAsState(
                                        if (isDragging) 16.dp else 0.dp,
                                        label = "reorder"
                                    )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                        .shadow(elevation.value)
                                ) {
                                    Text(modifier = Modifier.weight(1f), text = it.name)
                                    Icon(
                                        modifier = Modifier
                                            .padding(start = 16.dp)
                                            .detectReorder(reorderState),
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = null
                                    )
                                }
                            }
                        }
                    }

                },
                dismissButton = {
                    TextButton(onClick = { _reorder = false }) {
                        Text(stringResource(id = R.string.dialog_cancel))
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        _reorder = false
                        viewModel.setAccountsOrder(accountsList.map { it.id })
                    }) {
                        Text(stringResource(id = R.string.dialog_ok))
                    }
                }
            )
        }

        AccountsListScreen(
            accounts = accounts,
            onClick = { id, type ->
                viewModel.setAccountId(id)
                val intent = AccountDetailsActivity.newIntent(requireContext(), id, type)
                requireContext().startActivity(intent)
            }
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

    private fun reorderAccount(apply: Boolean) {
        mOptionsMenu?.findItem(R.id.menu_account_view_mode)?.isEnabled = true
        if (apply) {
            viewModel.setAccountsOrder(mAdapter.mAccounts.map { it.account.id })
        }
        mAdapter.reorderMode = false
        mOptionsMenu?.findItem(R.id.menu_account_list_reorder)?.isEnabled = true
//        binding.accountListReorderApply.setOnClickListener(null)
//        binding.accountListReorderApply.visibility = View.GONE
//        binding.buttonAdd.visibility = View.VISIBLE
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
        requireActivity().supportFragmentManager.let { fm ->
            AccountMenuBottomSheetFragment.newInstance(account).apply {
                onProjection = { accountProjection(it) }
                onEditAccount = { editAccount(it) }
                onDeleteAccount = { deleteAccount(it) }
                show(fm, tag)
            }
        }
    }

    private fun accountProjection(account: Account) =
        startActivity(AccountProjectionActivity.newIntent(requireContext(), account.id))

    private fun editAccount(account: Account) =
        startActivity(AccountEditActivity.newIntent(context, account.id, account.type))

    private fun deleteAccount(account: Account) =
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
                viewModel.resetDashboard()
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
