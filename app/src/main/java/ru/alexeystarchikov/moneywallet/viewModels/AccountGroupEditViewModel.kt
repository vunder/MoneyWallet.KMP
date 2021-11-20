package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

class AccountGroupEditViewModel @Inject internal constructor(
    private val mDatabase: MoneyWalletDatabase,
    private val eventBus: EventBus
) : ViewModel() {
    private var mGroup: AccountsGroup? = null
    private var mAccounts: MutableList<Account>? = null
    private var mChanged = false
    private val mNameData = MutableLiveData<String>()
    private val mAccountsData = MutableLiveData<List<Account>>()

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
        val localChanged = mAccounts?.add(account) ?: false
        mChanged = mChanged || localChanged
        if (localChanged)
            raiseAccount(mAccounts)
    }

    fun deleteAccount(account: Account?) {
        if (account == null) {
            return
        }
        for (item in mAccounts!!) {
            if (item.id == account.id) {
                mChanged = true
                mAccounts?.remove(item)
                break
            }
        }
        if (mChanged)
            raiseAccount(mAccounts)
    }

    fun save() {
        if (mChanged && mGroup != null) {
            val dao = mDatabase.accountDao
            mGroup!!.name = mNameData.value!!
            if (mGroup!!.id.isNotEmpty()) {
                dao.update(mGroup!!)
            } else {
                dao.add(mGroup!!)
            }
            dao.clearGroup(mGroup!!.id)
            mAccounts?.forEach { dao.add(AccountGroupPair(mGroup!!.id, it.id)) }
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("AccountsGroup", mGroup)
            )
        }
        mChanged = false
    }

    fun name(): LiveData<String> {
        return mNameData
    }

    fun accounts(): LiveData<List<Account>> {
        return mAccountsData
    }

    fun hadChanged(): Boolean {
        return mChanged
    }

    fun discardChanges() {
        mChanged = false
    }

    fun raiseName(value: String?) {
        mChanged = mChanged || (mNameData.value ?: "") != (value ?: "")
        mNameData.postValue(value ?: "")
    }

    private fun raiseAccount(accounts: List<Account>?) {
        mAccountsData.postValue(accounts?.toMutableList())
    }
}
