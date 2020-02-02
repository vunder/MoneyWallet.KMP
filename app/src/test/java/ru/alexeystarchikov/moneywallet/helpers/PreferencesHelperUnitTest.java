package ru.alexeystarchikov.moneywallet.helpers;

import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.powermock.api.mockito.PowerMockito;
import org.powermock.core.classloader.annotations.PrepareForTest;
import org.powermock.modules.junit4.PowerMockRunner;

import java.util.ArrayList;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Account;

import static org.junit.Assert.assertEquals;

@RunWith(PowerMockRunner.class)
@PrepareForTest(PreferenceManager.class)
public class PreferencesHelperUnitTest {
    private SharedPreferences mPreferences;

    @Before
    public void Setup() {
        mPreferences = Mockito.mock(SharedPreferences.class);
        PowerMockito.mockStatic(PreferenceManager.class);
        Mockito.when(PreferenceManager.getDefaultSharedPreferences(null)).thenReturn(mPreferences);
    }

    @Test
    public void reorderAccountList_should_not_change_list() {
        List<Account> accounts = new ArrayList<>();
        accounts.add(createAcccount(1, "3"));
        accounts.add(createAcccount(2, "2"));
        accounts.add(createAcccount(3, "1"));
        Mockito.when(mPreferences.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)).thenReturn(true);

        PreferencesHelper.reorderAccountList(accounts, null);
        assertEquals("Account order should not change", 1, accounts.get(0).getId());
    }

    @Test
    public void reorderAccountList_hide_closed_accounts() {
        List<Account> accounts = new ArrayList<>();
        accounts.add(createAcccount(1, "3"));
        accounts.add(createAcccount(2, "2", false));
        accounts.add(createAcccount(3, "1"));
        Mockito.when(mPreferences.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)).thenReturn(false);

        PreferencesHelper.reorderAccountList(accounts, null);
        assertEquals("Should remove hidden accounts", 2, accounts.size());
    }

    @Test
    public void reorderAccountList_should_reorder_accounts() {
        List<Account> accounts = new ArrayList<>();
        accounts.add(createAcccount(1, "Boo"));
        accounts.add(createAcccount(2, "Foo"));
        accounts.add(createAcccount(3, "Goo"));
        Mockito.when(mPreferences.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)).thenReturn(false);
        Mockito.when(mPreferences.getString(PreferencesHelper.ACCOUNTS_ORDER, "")).thenReturn("3,1,2");

        PreferencesHelper.reorderAccountList(accounts, null);
        assertEquals("Should reorder 1 account", "Goo", accounts.get(0).getName());
        assertEquals("Should reorder 2 account", "Boo", accounts.get(1).getName());
        assertEquals("Should reorder 3 account", "Foo", accounts.get(2).getName());
    }

    @Test
    public void reorderAccountList_should_reorder_accounts_in_list() {
        List<Account> accounts = new ArrayList<>();
        accounts.add(createAcccount(1, "Boo"));
        accounts.add(createAcccount(2, "Foo"));
        accounts.add(createAcccount(3, "Goo"));
        accounts.add(createAcccount(4, "A1"));
        accounts.add(createAcccount(5, "A2"));
        Mockito.when(mPreferences.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)).thenReturn(false);
        Mockito.when(mPreferences.getString(PreferencesHelper.ACCOUNTS_ORDER, "")).thenReturn("5,1,3");

        PreferencesHelper.reorderAccountList(accounts, null);
        assertEquals("Should reorder 1 account", 5, accounts.get(0).getId());
        assertEquals("Should reorder 2 account", 1, accounts.get(1).getId());
        assertEquals("Should reorder 3 account", 3, accounts.get(2).getId());
        assertEquals("Should reorder 4 account", 2, accounts.get(3).getId());
        assertEquals("Should reorder 5 account", 4, accounts.get(4).getId());
    }

    @Test
    public void reorderAccountList_should_reorder_accounts_and_remove_closed() {
        List<Account> accounts = new ArrayList<>();
        accounts.add(createAcccount(1, "Boo"));
        accounts.add(createAcccount(2, "Foo", false));
        accounts.add(createAcccount(3, "Goo"));
        accounts.add(createAcccount(4, "A1"));
        accounts.add(createAcccount(5, "A2", false));
        Mockito.when(mPreferences.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)).thenReturn(false);
        Mockito.when(mPreferences.getString(PreferencesHelper.ACCOUNTS_ORDER, "")).thenReturn("5,1,3");

        PreferencesHelper.reorderAccountList(accounts, null);
        assertEquals("Should remove closed accounts", 3, accounts.size());
        assertEquals("Should reorder 2 account", 1, accounts.get(0).getId());
        assertEquals("Should reorder 3 account", 3, accounts.get(1).getId());
        assertEquals("Should reorder 5 account", 4, accounts.get(2).getId());
    }

    private Account createAcccount(int id, String name) {
        return createAcccount(id, name, true);
    }

    private Account createAcccount(int id, String name, boolean isOpen) {
        Account account = new Account();
        account.setId(id);
        account.setName(name);
        account.setOpen(isOpen);
        return account;
    }
}
