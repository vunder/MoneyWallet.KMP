package ru.alexeystarchikov.moneywallet.helpers

import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito
import org.powermock.api.mockito.PowerMockito
import org.powermock.core.classloader.annotations.PrepareForTest
import org.powermock.modules.junit4.PowerMockRunner
import ru.alexeystarchikov.moneywallet.models.Account
import java.util.*

@RunWith(PowerMockRunner::class)
@PrepareForTest(PreferenceManager::class)
class PreferencesHelperUnitTest {
    private var mPreferences: SharedPreferences? = null

    @Before
    fun setup() {
        mPreferences = Mockito.mock(SharedPreferences::class.java)
        PowerMockito.mockStatic(PreferenceManager::class.java)
        Mockito.`when`(PreferenceManager.getDefaultSharedPreferences(null)).thenReturn(mPreferences)
    }

    @Test
    fun reorderAccountList_should_not_change_list() {
        val accounts: MutableList<Account> = ArrayList()
        accounts.add(createAcccount(1, "3"))
        accounts.add(createAcccount(2, "2"))
        accounts.add(createAcccount(3, "1"))
        Mockito.`when`(mPreferences!!.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)).thenReturn(true)
        PreferencesHelper.reorderAccountList(accounts, null)
        Assert.assertEquals("Account order should not change", 1, accounts[0].id.toLong())
    }

    @Test
    fun reorderAccountList_hide_closed_accounts() {
        val accounts: MutableList<Account> = ArrayList()
        accounts.add(createAcccount(1, "3"))
        accounts.add(createAcccount(2, "2", false))
        accounts.add(createAcccount(3, "1"))
        Mockito.`when`(mPreferences!!.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)).thenReturn(false)
        PreferencesHelper.reorderAccountList(accounts, null)
        Assert.assertEquals("Should remove hidden accounts", 2, accounts.size.toLong())
    }

    @Test
    fun reorderAccountList_should_reorder_accounts() {
        val accounts: MutableList<Account> = ArrayList()
        accounts.add(createAcccount(1, "Boo"))
        accounts.add(createAcccount(2, "Foo"))
        accounts.add(createAcccount(3, "Goo"))
        Mockito.`when`(mPreferences!!.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)).thenReturn(false)
        Mockito.`when`(mPreferences!!.getString(PreferencesHelper.ACCOUNTS_ORDER, "")).thenReturn("3,1,2")
        PreferencesHelper.reorderAccountList(accounts, null)
        Assert.assertEquals("Should reorder 1 account", "Goo", accounts[0].name)
        Assert.assertEquals("Should reorder 2 account", "Boo", accounts[1].name)
        Assert.assertEquals("Should reorder 3 account", "Foo", accounts[2].name)
    }

    @Test
    fun reorderAccountList_should_reorder_accounts_in_list() {
        val accounts: MutableList<Account> = ArrayList()
        accounts.add(createAcccount(1, "Boo"))
        accounts.add(createAcccount(2, "Foo"))
        accounts.add(createAcccount(3, "Goo"))
        accounts.add(createAcccount(4, "A1"))
        accounts.add(createAcccount(5, "A2"))
        Mockito.`when`(mPreferences!!.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)).thenReturn(false)
        Mockito.`when`(mPreferences!!.getString(PreferencesHelper.ACCOUNTS_ORDER, "")).thenReturn("5,1,3")
        PreferencesHelper.reorderAccountList(accounts, null)
        Assert.assertEquals("Should reorder 1 account", 5, accounts[0].id.toLong())
        Assert.assertEquals("Should reorder 2 account", 1, accounts[1].id.toLong())
        Assert.assertEquals("Should reorder 3 account", 3, accounts[2].id.toLong())
        Assert.assertEquals("Should reorder 4 account", 2, accounts[3].id.toLong())
        Assert.assertEquals("Should reorder 5 account", 4, accounts[4].id.toLong())
    }

    @Test
    fun reorderAccountList_should_reorder_accounts_and_remove_closed() {
        val accounts: MutableList<Account> = ArrayList()
        accounts.add(createAcccount(1, "Boo"))
        accounts.add(createAcccount(2, "Foo", false))
        accounts.add(createAcccount(3, "Goo"))
        accounts.add(createAcccount(4, "A1"))
        accounts.add(createAcccount(5, "A2", false))
        Mockito.`when`(mPreferences!!.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)).thenReturn(false)
        Mockito.`when`(mPreferences!!.getString(PreferencesHelper.ACCOUNTS_ORDER, "")).thenReturn("5,1,3")
        PreferencesHelper.reorderAccountList(accounts, null)
        Assert.assertEquals("Should remove closed accounts", 3, accounts.size.toLong())
        Assert.assertEquals("Should reorder 2 account", 1, accounts[0].id.toLong())
        Assert.assertEquals("Should reorder 3 account", 3, accounts[1].id.toLong())
        Assert.assertEquals("Should reorder 5 account", 4, accounts[2].id.toLong())
    }

    private fun createAcccount(id: Int, name: String, isOpen: Boolean = true): Account {
        val account = Account()
        account.id = id
        account.name = name
        account.isOpen = isOpen
        return account
    }
}