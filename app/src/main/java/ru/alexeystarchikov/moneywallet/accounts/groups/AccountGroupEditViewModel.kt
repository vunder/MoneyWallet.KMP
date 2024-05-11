package ru.alexeystarchikov.moneywallet.accounts.groups

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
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
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class, SavedStateHandleSaveableApi::class)
@HiltViewModel
class AccountGroupEditViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _idFlow = MutableStateFlow(emptyGuid())

    val isNewGroup = _idFlow.map { it.isEmpty() }
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    val name = savedStateHandle.getStateFlow("name", "")

    private var _changedFlow = MutableStateFlow(false)

    private val _uiState = MutableStateFlow(
        GroupEditState(
            name = "",
            isNameEmpty = false,
            accounts = emptyList()
        )
    )
    private var _lastDeleteOperation: Triple<AccountWithCurrency, Int, Boolean>? = null

    val changed = _changedFlow.asStateFlow()
    val uiState = _uiState.asStateFlow()

    fun setGroupId(id: UUID) {
        _idFlow.update { id }
        _changedFlow.update { false }
    }

    fun setName(value: String) {
        savedStateHandle["name"] = value
        _changedFlow.update { true }
    }

    fun addAccount(account: Account?) {
        if (account == null) {
            return
        }

        val accountInfo = database.accountRepo.getWithCurrency(account.id) ?: return
        _uiState.update { it.copy(accounts = it.accounts.toList() + listOf(accountInfo)) }
        _changedFlow.update { true }
        _lastDeleteOperation = null
    }

    /**
     * @return Previous "has changes" value in order to perform correct "undo" operation
     */
    fun deleteAccount(account: AccountWithCurrency?) {
        val prevChangedState = _changedFlow.value
        if (account == null) {
            return
        }

        var pos = -1
        _uiState.update {
            pos = it.accounts.indexOf(account)
            it.copy(accounts = it.accounts.toList() - setOf(account))
        }
        _changedFlow.update { true }

        _lastDeleteOperation = Triple(account, pos, prevChangedState)
    }

    fun undoDelete() {
        _lastDeleteOperation?.let { op ->
            _uiState.update {
                it.copy(accounts = it.accounts.toMutableList().apply { add(op.second, op.first) })
            }
            _changedFlow.update { op.third }
        }
        _lastDeleteOperation = null
    }

    fun moveAccount(fromPosition: Int, toPosition: Int) {
        _uiState.update {
            it.copy(accounts = it.accounts.toMutableList().apply {
                val item = this.removeAt(fromPosition)
                this.add(toPosition, item)
            })
        }
        _changedFlow.update { true }
        _lastDeleteOperation = null
    }

    fun save() {
        if (!_changedFlow.value)
            return

        viewModelScope.launch {
            val id = _idFlow.value
            val group = if (id.isNotEmpty()) {
                val group = database.accountDao.getGroup(id).first() ?: return@launch
                group.name = _uiState.value.name
                database.accountDao.update(group)
                database.accountDao.clearGroup(id)
                group
            } else {
                AccountsGroup(name = _uiState.value.name).apply {
                    database.accountDao.add(this)
                }
            }
            _uiState.value.accounts.forEachIndexed { index, account ->
                database.accountDao.add(
                    AccountGroupPair(
                        groupId = group.id,
                        accountId = account.account.id,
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
                .flatMapLatest { database.accountDao.getGroup(it) }
                .filterNotNull()
                .collect { group ->
                    savedStateHandle["name"] = group.name
//                    savedStateHandle["currencyId"] = account.currency.id
//                    savedStateHandle["additional_info"] = account.account.additionalInfo
                }
        }
    }
}
