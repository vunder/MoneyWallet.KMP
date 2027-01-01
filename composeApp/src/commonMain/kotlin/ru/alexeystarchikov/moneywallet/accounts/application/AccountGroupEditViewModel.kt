package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountGroupEditError
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class AccountGroupEditViewModel(
    private val database: IMoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle,
    preferenceAccessor: ApplicationPreferenceAccessor,
    private val accountUiModelFactory: AccountUiModelFactory
) : ViewModel() {
    private val _idFlow = MutableStateFlow(emptyGuid())

    /** The group as it is in the database; null for a new one */
    private val _savedGroup = MutableStateFlow<AccountGroupDetails?>(null)
    private val _accounts = savedStateHandle.getStateFlow<List<String>>("accounts", emptyList())
    private val _currencies =
        database.currencyRepo.observeAll
            .map { list -> list.associateBy { it.id } }
            .shareIn(viewModelScope, SharingStarted.Lazily, 1)

    private val _errorsChannel = Channel<AccountGroupEditError>()
    val errors = _errorsChannel.receiveAsFlow()


    val isNewGroup = _idFlow.map { it.isEmpty() }
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    val name = savedStateHandle.getStateFlow("name", "")

    val accounts =
        combine(
            database.accountRepo.allWithBalance,
            _accounts.map { it.map { x -> x.toUUID() } },
            _currencies
        ) { accounts, ids, currencies ->
            ids
                // An account may be deleted in the list next to the editor
                .mapNotNull { accounts.firstOrNull { x -> x.id == it } }
                .map {
                    accountUiModelFactory.create(
                        it,
                        currencies[it.currencyId] ?: Currency.UNKNOWN
                    )
                }
                .toImmutableList()
        }.stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    val availableAccounts = combine(
        database.accountRepo.allWithBalance,
        _accounts.map { it.map { x -> x.toUUID() } },
        _currencies,
        preferenceAccessor.showClosedAccountsFlow
    ) { accounts, groupAccounts, currencies, showClosed ->
        accounts
            .filter { it.isOpen || showClosed }
            .filter { !groupAccounts.contains(it.id) }
            .map { accountUiModelFactory.create(it, currencies[it.currencyId] ?: Currency.UNKNOWN) }
            .toImmutableList()
    }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    private val _changed = savedStateHandle.getStateFlow("changed", false)
    val changed = _changed

    private val _isDeleted = MutableStateFlow(false)

    /** The open group no longer exists, e.g. it was deleted in the list next to the editor */
    val isDeleted = _isDeleted.asStateFlow()

    fun setGroupId(id: Uuid) {
        _idFlow.update { id }
    }

    fun setName(value: String) {
        savedStateHandle["name"] = value
        doChange()
    }

    fun addAccount(accountId: Uuid) {
        savedStateHandle["accounts"] = _accounts.value + listOf(accountId.asString())
        doChange()
    }

    fun deleteAccount(accountId: Uuid) {
        savedStateHandle["accounts"] = _accounts.value.filter { it != accountId.asString() }
        doChange()
    }

    fun applyOrder(value: List<Uuid>) {
        savedStateHandle["accounts"] = value.map { it.asString() }
        doChange()
    }

    fun save(onSave: () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        if (!_changed.value) {
//            _errorsChannel.send(AccountGroupEditError.NoError)
            onSave()
            return@launch
        }

        if (name.value.trim().isEmpty()) {
            _errorsChannel.send(AccountGroupEditError.EmptyName)
            return@launch
        }

        val id = _idFlow.value
        val group = if (id.isNotEmpty()) {
            val group = database.accountDao.getGroup(id).first() ?: return@launch
            group.name = name.value.trim()
            database.accountDao.update(group)
            database.accountDao.clearGroup(id)
            group
        } else {
            AccountsGroup(id = Uuid.new(), name = name.value).apply {
                database.accountDao.addGroup(this)
            }
        }
        _accounts.value.forEachIndexed { index, accountId ->
            database.accountDao.addPair(
                AccountGroupPair(
                    id = Uuid.new(),
                    accountGroupId = group.id,
                    accountId = accountId.toUUID(),
                    order = index
                )
            )
        }
        GlobalBus.post(DataChangeNotification("AccountsGroup", group))
        savedStateHandle["changed"] = false
        onSave()
    }

    private fun doChange() = savedStateHandle.set("changed", true)

    /** Goes back to the saved group: the editor may stay open when the same group is picked again */
    fun discardChanges() {
        showGroup(_savedGroup.value)
        savedStateHandle["changed"] = false
    }

    private fun showGroup(group: AccountGroupDetails?) {
        savedStateHandle["name"] = group?.accountsGroup?.name ?: ""
        savedStateHandle["accounts"] =
            group?.pairs.orEmpty().sortedBy { it.order }.map { it.accountId.asString() }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            _idFlow
                .filter { it.isNotEmpty() }
                .flatMapLatest { database.accountDao.getGroupDetails(it) }
                .collect { group ->
                    if (group == null) {
                        _isDeleted.value = _savedGroup.value != null
                        return@collect
                    }
                    _savedGroup.value = group
                    // Groups may change in the list next to the editor or by sync
                    if (!_changed.value)
                        showGroup(group)
                }
        }
    }
}
