package ru.alexeystarchikov.moneywallet.accounts.groups

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AccountGroupEditViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle,
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    private val accountUiModelFactory: AccountUiModelFactory
) : ViewModel() {
    private val _idFlow = MutableStateFlow(emptyGuid())
    private val _accounts = savedStateHandle.getStateFlow<List<UUID>>("accounts", emptyList())
    private val _trigger = MutableStateFlow(0)
    private val _accountsFlow = _trigger.map { _accounts.first() }

    val isNewGroup = _idFlow.map { it.isEmpty() }
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    val name = savedStateHandle.getStateFlow("name", "")
    val accounts =
        combine(database.accountRepo.allWithCurrencyAndBalance, _accountsFlow) { accounts, ids ->
            ids
                .map { accounts.first { x -> x.account.id == it  } }
                .map { accountUiModelFactory.create(it.account, it.currency) }
                .toImmutableList()
        }.stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    val availableAccounts = combine(
        database.accountRepo.allWithCurrencyAndBalance,
        _accounts
    ) { accounts, groupAccounts ->
        accounts
            .filter { it.account.isOpen || preferenceAccessor.showClosedAccounts }
            .filter { !groupAccounts.contains(it.account.id) }
            .map { accountUiModelFactory.create(it.account, it.currency) }
            .toImmutableList()
    }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    private var _changedFlow = MutableStateFlow(false)

    val changed = _changedFlow.asStateFlow()

    fun setGroupId(id: UUID) {
        _idFlow.update { id }
        _changedFlow.update { false }
    }

    fun setName(value: String) {
        savedStateHandle["name"] = value
        _changedFlow.update { true }
    }

    fun addAccount(accountId: UUID) {
        savedStateHandle["accounts"] = _accounts.value + listOf(accountId)
        _trigger.update { x -> x + 1 }
        _changedFlow.update { true }
    }

    /**
     * @return Previous "has changes" value in order to perform correct "undo" operation
     */
    fun deleteAccount(accountId: UUID) {
        savedStateHandle["accounts"] = _accounts.value.filter { it != accountId }
        _trigger.update { x -> x + 1 }
        _changedFlow.update { true }
    }

    fun moveAccount(fromPosition: Int, toPosition: Int) {
        savedStateHandle["accounts"] = _accounts.value.toMutableList().apply {
            add(toPosition, removeAt(fromPosition))
        }
        _changedFlow.update { true }
    }

    fun save() {
        if (!_changedFlow.value)
            return

        viewModelScope.launch {
            val id = _idFlow.value
            val group = if (id.isNotEmpty()) {
                val group = database.accountDao.getGroup(id).first() ?: return@launch
                group.name = name.value
                database.accountDao.update(group)
                database.accountDao.clearGroup(id)
                group
            } else {
                AccountsGroup(name = name.value).apply {
                    database.accountDao.add(this)
                }
            }
            _accounts.value.forEachIndexed { index, accountId ->
                database.accountDao.add(
                    AccountGroupPair(
                        groupId = group.id,
                        accountId = accountId,
                        order = index
                    )
                )
            }
            GlobalBus.post(DataChangeNotification("AccountsGroup", group))
        }

        _changedFlow.update { false }
    }

    fun hadChanged(): Boolean = _changedFlow.value

    fun discardChanges() = _changedFlow.update { false }

    init {
        viewModelScope.launch {
            _idFlow
                .filter { it.isNotEmpty() }
                .flatMapLatest { database.accountDao.getGroupDetails(it) }
                .filterNotNull()
                .collect { group ->
                    savedStateHandle["name"] = group.accountsGroup.name
                    savedStateHandle["accounts"] = group.accounts.map { it.id }
                }
        }
    }
}
