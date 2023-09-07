package ru.alexeystarchikov.moneywallet.accounts.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

@HiltViewModel
class AccountGroupEditViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private var _id = emptyGuid()
    private var _changed = false
    private val _uiState = MutableStateFlow(
        GroupEditState(
            name = "",
            isNameEmpty = false,
            accounts = emptyList()
        )
    )
    private var _lastDeleteOperation: Triple<AccountWithCurrency, Int, Boolean>? = null

    val uiState = _uiState.asStateFlow()

    fun setGroupId(id: UUID) {
        _id = id
        if (id.isNotEmpty()) {
            viewModelScope.launch {
                val group = database.accountDao.getGroup(id).first() ?: return@launch
                val accounts = database.accountDao.getGroupAccountsWithCurrencies(id).first()
                _uiState.update { it.copy(name = group.name, accounts = accounts) }
            }
        }
        _changed = false
    }

    fun setName(value: String?) {
        if (_uiState.value.name != (value ?: "")) {
            _uiState.update { it.copy(name = value ?: "", isNameEmpty = value.isNullOrBlank()) }
            _changed = true
        }
    }

    fun addAccount(account: Account?) {
        if (account == null) {
            return
        }

        val accountInfo = database.accountRepo.getWithCurrency(account.id) ?: return
        _uiState.update { it.copy(accounts = it.accounts.toList() + listOf(accountInfo)) }
        _changed = true
        _lastDeleteOperation = null
    }

    /**
     * @return Previous "has changes" value in order to perform correct "undo" operation
     */
    fun deleteAccount(account: AccountWithCurrency?) {
        val prevChangedState = _changed
        if (account == null) {
            return
        }

        var pos = -1
        _uiState.update {
            pos = it.accounts.indexOf(account)
            it.copy(accounts = it.accounts.toList() - setOf(account))
        }
        _changed = true

        _lastDeleteOperation = Triple(account, pos, prevChangedState)
    }

    fun undoDelete() {
        _lastDeleteOperation?.let { op ->
            _uiState.update {
                it.copy(accounts = it.accounts.toMutableList().apply { add(op.second, op.first) })
            }
            _changed = op.third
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
        _changed = true
        _lastDeleteOperation = null
    }

    fun save() {
        if (!_changed)
            return

        viewModelScope.launch {
            val group = if (_id.isNotEmpty()) {
                val group = database.accountDao.getGroup(_id).first() ?: return@launch
                group.name = _uiState.value.name
                database.accountDao.update(group)
                database.accountDao.clearGroup(_id)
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

        _changed = false
    }

    fun hadChanged(): Boolean = _changed

    fun discardChanges() {
        _changed = false
    }
}
