package ru.alexeystarchikov.moneywallet.ViewModels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.StringUtils.textChanged
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import java.util.*
import javax.inject.Inject

class AccountGroupEditViewModel @Inject internal constructor(private val mDatabase: MoneyWalletDatabase) : ViewModel() {
    private var mGroup: AccountsGroup? = null
    private var mAccounts: MutableList<Account>? = null
    private var mChanged = false
    private val mNameData = MutableLiveData<String>()
    private val mAccountsData = MutableLiveData<List<Account>>()

    fun setGroupId(id: Int) {
        if (mGroup == null || mGroup!!.id != id) {
            if (id > 0) {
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
        mChanged = true
        mAccounts?.remove(account)
        raiseAccount(mAccounts)
    }

    fun deleteAccount(account: Account?) {
        if (account == null) {
            return
        }
        mChanged = true
        for (item in mAccounts!!) {
            if (item.id == account.id) {
                mAccounts?.remove(item)
                break
            }
        }
        raiseAccount(mAccounts)
    }

    fun save() {
        if (mChanged) {
            val dao = mDatabase.accountDao
            mGroup!!.name = mNameData.value!!
            if (mGroup!!.id > 0) {
                dao.update(mGroup)
            } else {
                val id = dao.add(mGroup)
                mGroup!!.id = id.toInt()
            }
            dao.clearGroup(mGroup!!.id)
            for ((id) in mAccounts!!) {
                val pair = AccountGroupPair(mGroup!!.id, id)
                dao.add(pair)
            }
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

    fun discartChanges() {
        mChanged = false
    }

    fun raiseName(value: String?) {
        mChanged = mChanged || textChanged(mNameData.value, value)
        mNameData.postValue(value ?: "")
    }

    private fun raiseAccount(accounts: List<Account>?) {
        mAccountsData.postValue(accounts?.toMutableList())
    }
}
