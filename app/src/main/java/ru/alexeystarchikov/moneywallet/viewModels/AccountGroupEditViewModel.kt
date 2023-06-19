package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

@HiltViewModel
class AccountGroupEditViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase
) : ViewModel() {
    private var mGroup: AccountsGroup? = null
    private var mAccounts = mutableListOf<Account>()
    private var mChanged = false
    private val _nameFlow = MutableStateFlow("")
    private val _accountsFlow = MutableStateFlow<List<Account>>(emptyList())

    fun setGroupId(id: UUID) {
        if (mGroup == null || mGroup!!.id != id) {
            if (id.isNotEmpty()) {
                mGroup = mDatabase.accountDao.getGroup(id)
                mAccounts = mDatabase.accountDao.getGroupAccounts(id).toMutableList()
            }
            if (mGroup == null) {
                mGroup = AccountsGroup()
                mAccounts = ArrayList()
            }
            raiseName(mGroup!!.name)
            raiseAccount(mAccounts)
        }
        mChanged = false
    }

    fun addAccount(account: Account?) {
        if (account == null) {
            return
        }
        val localChanged = mAccounts.add(account)
        mChanged = mChanged || localChanged
        if (localChanged)
            raiseAccount(mAccounts)
    }

    fun deleteAccount(account: Account?) {
        if (account == null) {
            return
        }
        if (mAccounts.remove(account)) {
            mChanged = true
            raiseAccount(mAccounts)
        }
    }

    fun save() {
        if (mChanged && mGroup != null) {
            val dao = mDatabase.accountDao
            mGroup!!.name = _nameFlow.value
            if (mGroup!!.id.isNotEmpty()) {
                dao.update(mGroup!!)
            } else {
                dao.add(mGroup!!)
            }
            dao.clearGroup(mGroup!!.id)
            mAccounts.forEach { dao.add(AccountGroupPair(mGroup!!.id, it.id)) }
            GlobalBus.post(DataChangeNotification("AccountsGroup", mGroup))
        }
        mChanged = false
    }

    fun name() = _nameFlow.asStateFlow()
    fun accounts() = _accountsFlow.asStateFlow()
    val currencies = mDatabase.currencyRepo.observeAll

    fun hadChanged(): Boolean {
        return mChanged
    }

    fun discardChanges() {
        mChanged = false
    }

    fun raiseName(value: String?) {
        mChanged = mChanged || _nameFlow.value != (value ?: "")
        _nameFlow.update { value ?: "" }
    }

    private fun raiseAccount(accounts: List<Account>) {
        viewModelScope.launch {
            accounts.filter { it.balance == null }.forEach {
                it.balance = mDatabase.accountDao.getBalance(it.id)
            }
            _accountsFlow.emit(accounts.toList())
        }
    }
}
