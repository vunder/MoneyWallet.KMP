package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import org.junit.Assert
import org.junit.Before
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.MockitoAnnotations
import org.powermock.api.mockito.PowerMockito
import org.powermock.core.classloader.annotations.PrepareForTest
import org.powermock.modules.junit4.PowerMockRunner
import org.powermock.reflect.Whitebox
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.models.Account
import java.util.*

@RunWith(PowerMockRunner::class)
@PrepareForTest(PreferenceManager::class, BuildConfig::class)
class PreferencesHelperUnitTest {
    @Mock
    lateinit var mockContext: Context

    private var mPreferences: SharedPreferences? = null

    @Before
    fun setup() {
        MockitoAnnotations.initMocks(this)
        mPreferences = Mockito.mock(SharedPreferences::class.java)
        PowerMockito.mockStatic(PreferenceManager::class.java)
        Mockito.`when`(PreferenceManager.getDefaultSharedPreferences(mockContext))
            .thenReturn(mPreferences)
        Whitebox.setInternalState(BuildConfig::class.java, "DEBUG", false)
    }

    @Test
    fun reorderAccountList_should_not_change_list() {
        val accounts: MutableList<AccountWithCurrency> = ArrayList()
        val ids = Array(3) { UUID.randomUUID() }
        accounts.add(createAccount(ids[0], "3"))
        accounts.add(createAccount(ids[1], "2"))
        accounts.add(createAccount(ids[2], "1"))
        Mockito.`when`(mPreferences!!.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true))
            .thenReturn(true)
        PreferencesHelper.reorderAccountList(accounts, mockContext)
        Assert.assertEquals("Account order should not change", ids[0], accounts[0].account.id)
    }

    @Test
    fun reorderAccountList_hide_closed_accounts() {
        val accounts: MutableList<AccountWithCurrency> = ArrayList()
        accounts.add(createAccount(UUID.randomUUID(), "3"))
        accounts.add(createAccount(UUID.randomUUID(), "2", false))
        accounts.add(createAccount(UUID.randomUUID(), "1"))
        Mockito.`when`(mPreferences!!.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true))
            .thenReturn(false)
        PreferencesHelper.reorderAccountList(accounts, mockContext)
        Assert.assertEquals("Should remove hidden accounts", 2, accounts.size.toLong())
    }

    @Test
    fun reorderAccountList_should_reorder_accounts() {
        val accounts: MutableList<AccountWithCurrency> = ArrayList()
        val ids = Array(3) { UUID.randomUUID() }
        accounts.add(createAccount(ids[0], "Boo"))
        accounts.add(createAccount(ids[1], "Foo"))
        accounts.add(createAccount(ids[2], "Goo"))
        Mockito.`when`(mPreferences!!.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true))
            .thenReturn(false)
        Mockito.`when`(mPreferences!!.getString(PreferencesHelper.ACCOUNTS_ORDER, ""))
            .thenReturn("${ids[2].asString()},${ids[0].asString()},${ids[1].asString()}")
        PreferencesHelper.reorderAccountList(accounts, mockContext)
        Assert.assertEquals("Should reorder 1 account", "Goo", accounts[0].account.name)
        Assert.assertEquals("Should reorder 2 account", "Boo", accounts[1].account.name)
        Assert.assertEquals("Should reorder 3 account", "Foo", accounts[2].account.name)
    }

    @Test
    fun reorderAccountList_should_reorder_accounts_in_list() {
        val accounts: MutableList<AccountWithCurrency> = ArrayList()
        val ids = Array(5) { UUID.randomUUID() }
        accounts.add(createAccount(ids[0], "Boo"))
        accounts.add(createAccount(ids[1], "Foo"))
        accounts.add(createAccount(ids[2], "Goo"))
        accounts.add(createAccount(ids[3], "A1"))
        accounts.add(createAccount(ids[4], "A2"))
        Mockito.`when`(mPreferences!!.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true))
            .thenReturn(false)
        Mockito.`when`(mPreferences!!.getString(PreferencesHelper.ACCOUNTS_ORDER, ""))
            .thenReturn("${ids[4].asString()},${ids[0].asString()},${ids[2].asString()}")
        PreferencesHelper.reorderAccountList(accounts, mockContext)
        Assert.assertEquals("Should reorder 1 account", ids[4], accounts[0].account.id)
        Assert.assertEquals("Should reorder 2 account", ids[0], accounts[1].account.id)
        Assert.assertEquals("Should reorder 3 account", ids[2], accounts[2].account.id)
        Assert.assertEquals("Should reorder 4 account", ids[1], accounts[3].account.id)
        Assert.assertEquals("Should reorder 5 account", ids[3], accounts[4].account.id)
    }

    @Test
    fun reorderAccountList_should_reorder_accounts_and_remove_closed() {
        val accounts: MutableList<AccountWithCurrency> = ArrayList()
        val ids = Array(5) { UUID.randomUUID() }
        accounts.add(createAccount(ids[0], "Boo"))
        accounts.add(createAccount(ids[1], "Foo", false))
        accounts.add(createAccount(ids[2], "Goo"))
        accounts.add(createAccount(ids[3], "A1"))
        accounts.add(createAccount(ids[4], "A2", false))
        Mockito.`when`(mPreferences!!.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true))
            .thenReturn(false)
        Mockito.`when`(mPreferences!!.getString(PreferencesHelper.ACCOUNTS_ORDER, ""))
            .thenReturn("${ids[4].asString()},${ids[0].asString()},${ids[2].asString()}")
        PreferencesHelper.reorderAccountList(accounts, mockContext)
        Assert.assertEquals("Should remove closed accounts", 3, accounts.size.toLong())
        Assert.assertEquals("Should reorder 2 account", ids[0], accounts[0].account.id)
        Assert.assertEquals("Should reorder 3 account", ids[2], accounts[1].account.id)
        Assert.assertEquals("Should reorder 5 account", ids[3], accounts[2].account.id)
    }

    @Test
    @Ignore
    fun `proVersionStatus should return Purchased in DEBUG app`() {
        Whitebox.setInternalState(BuildConfig::class.java, "DEBUG", true)
        Assert.assertEquals(
            PreferencesHelper.PurchaseStatus.Purchased,
            PreferencesHelper.proVersionStatus(mockContext)
        )
    }

    @Test
    fun `proVersionStatus should return Unknown when no AVAILABILITY key`() {
        Mockito.`when`(mPreferences?.contains("has_pro_version")).thenReturn(false)
        Assert.assertEquals(
            PreferencesHelper.PurchaseStatus.Unknown,
            PreferencesHelper.proVersionStatus(mockContext)
        )
    }

    @Test
    fun `proVersionStatus should return Unknown when no LAST_CHECK key`() {
        Mockito.`when`(mPreferences?.contains("has_pro_version")).thenReturn(true)
        Mockito.`when`(mPreferences?.contains("pro_version_last_check")).thenReturn(false)
        Assert.assertEquals(
            PreferencesHelper.PurchaseStatus.Unknown,
            PreferencesHelper.proVersionStatus(mockContext)
        )
    }

    @Test
    fun `proVersionStatus should return Unknown when checked 8 days ago`() {
        Mockito.`when`(mPreferences?.contains("has_pro_version")).thenReturn(true)
        Mockito.`when`(mPreferences?.contains("pro_version_last_check")).thenReturn(true)
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.add(Calendar.DATE, -8)
        Mockito.`when`(mPreferences?.getLong("pro_version_last_check", 0))
            .thenReturn(calendar.time.time)
        Assert.assertEquals(
            PreferencesHelper.PurchaseStatus.Unknown,
            PreferencesHelper.proVersionStatus(mockContext)
        )
    }

    @Test
    fun `proVersionStatus should return NotPurchased`() {
        Mockito.`when`(mPreferences?.contains("has_pro_version")).thenReturn(true)
        Mockito.`when`(mPreferences?.contains("pro_version_last_check")).thenReturn(true)
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.add(Calendar.DATE, -1)
        Mockito.`when`(mPreferences?.getLong("pro_version_last_check", 0))
            .thenReturn(calendar.time.time)
        Mockito.`when`(mPreferences?.getBoolean("has_pro_version", false)).thenReturn(false)
        Assert.assertEquals(
            PreferencesHelper.PurchaseStatus.NotPurchased,
            PreferencesHelper.proVersionStatus(mockContext)
        )
    }

    @Test
    fun `proVersionStatus should return Purchased`() {
        Mockito.`when`(mPreferences?.contains("has_pro_version")).thenReturn(true)
        Mockito.`when`(mPreferences?.contains("pro_version_last_check")).thenReturn(true)
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.add(Calendar.DATE, -1)
        Mockito.`when`(mPreferences?.getLong("pro_version_last_check", 0))
            .thenReturn(calendar.time.time)
        Mockito.`when`(mPreferences?.getBoolean("has_pro_version", false)).thenReturn(true)
        Assert.assertEquals(
            PreferencesHelper.PurchaseStatus.Purchased,
            PreferencesHelper.proVersionStatus(mockContext)
        )
    }

    @Test
    @Ignore
    fun `isProVersion should return true in DEBUG app`() {
        Whitebox.setInternalState(BuildConfig::class.java, "DEBUG", true)
        Assert.assertTrue(PreferencesHelper.isProVersion(mockContext))
    }

    @Test
    fun `isProVersion should return false when no AVAILABILITY key`() {
        Mockito.`when`(mPreferences?.contains("has_pro_version")).thenReturn(false)
        Assert.assertFalse(PreferencesHelper.isProVersion(mockContext))
    }

    @Test
    fun `isProVersion should return false when no LAST_CHECK key`() {
        Mockito.`when`(mPreferences?.contains("has_pro_version")).thenReturn(true)
        Mockito.`when`(mPreferences?.contains("pro_version_last_check")).thenReturn(false)
        Assert.assertFalse(PreferencesHelper.isProVersion(mockContext))
    }

    @Test
    fun `isProVersion should return false when checked 8 days ago`() {
        Mockito.`when`(mPreferences?.contains("has_pro_version")).thenReturn(true)
        Mockito.`when`(mPreferences?.contains("pro_version_last_check")).thenReturn(true)
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.add(Calendar.DATE, -8)
        Mockito.`when`(mPreferences?.getLong("pro_version_last_check", 0))
            .thenReturn(calendar.time.time)
        Assert.assertFalse(PreferencesHelper.isProVersion(mockContext))
    }

    @Test
    fun `isProVersion should return false`() {
        Mockito.`when`(mPreferences?.contains("has_pro_version")).thenReturn(true)
        Mockito.`when`(mPreferences?.contains("pro_version_last_check")).thenReturn(true)
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.add(Calendar.DATE, -1)
        Mockito.`when`(mPreferences?.getLong("pro_version_last_check", 0))
            .thenReturn(calendar.time.time)
        Mockito.`when`(mPreferences?.getBoolean("has_pro_version", false)).thenReturn(false)
        Assert.assertFalse(PreferencesHelper.isProVersion(mockContext))
    }

    @Test
    fun `isProVersion should return true`() {
        Mockito.`when`(mPreferences?.contains("has_pro_version")).thenReturn(true)
        Mockito.`when`(mPreferences?.contains("pro_version_last_check")).thenReturn(true)
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.add(Calendar.DATE, -1)
        Mockito.`when`(mPreferences?.getLong("pro_version_last_check", 0))
            .thenReturn(calendar.time.time)
        Mockito.`when`(mPreferences?.getBoolean("has_pro_version", false)).thenReturn(true)
        Assert.assertTrue(PreferencesHelper.isProVersion(mockContext))
    }

    @Test
    fun getAutoSyncEnabled_shouldReturnFalse_inCaseFalsePreference() {
        Mockito.`when`(mPreferences!!.getBoolean(PreferencesHelper.AUTO_SYNC, false))
            .thenReturn(false)
        Assert.assertEquals("Should return auto-sync flag", false, PreferencesHelper.getAutoSyncEnabled(mockContext))
    }

    @Test
    fun getAutoSyncEnabled_shouldReturnTrue_inCaseTruePreference() {
        Mockito.`when`(mPreferences!!.getBoolean(PreferencesHelper.AUTO_SYNC, false))
            .thenReturn(true)
        Assert.assertEquals("Should return auto-sync flag", true, PreferencesHelper.getAutoSyncEnabled(mockContext))
    }

    private fun createAccount(id: UUID, name: String, isOpen: Boolean = true): AccountWithCurrency =
        AccountWithCurrency().apply {
            account = Account(
                id = id,
                name = name,
                isOpen = isOpen
            )
        }
}
