package ru.alexeystarchikov.moneywallet.Dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountGroupPair;
import ru.alexeystarchikov.moneywallet.Models.AccountsGroup;

@Dao
public interface AccountDao {

    @Insert
    long add(Account account);

    @Insert
    long add(AccountsGroup group);

    @Insert
    long add(AccountGroupPair pair);

    @Update
    void update(Account account);

    @Update
    void update(AccountsGroup group);

    @Delete
    void remove(Account account);

    @Delete
    void remove(AccountsGroup group);

    @Delete
    void remove(AccountGroupPair pair);

    @Query("SELECT * FROM Account ORDER BY Name")
    LiveData<List<Account>> getAll();

    @Query("SELECT * FROM Account WHERE Name LIKE '%' || :query || '%' ORDER BY Name")
    LiveData<List<Account>> getAll(String query);

    @Query("SELECT * FROM Account WHERE (Name LIKE '%' || :query || '%') AND (IsOpen OR IsOpen!=:showClosedAccounts) ORDER BY Name")
    LiveData<List<Account>> getAll(String query, boolean showClosedAccounts);

    @Query("SELECT * FROM Account WHERE IsOpen OR IsOpen!=:showClosedAccounts")
    LiveData<List<Account>> getAll(boolean showClosedAccounts);

    @Query("SELECT * FROM Account ORDER BY Name")
    List<Account> all();

    @Query("SELECT * FROM Account WHERE AccountID=:id")
    Account get(int id);

    @Query("SELECT * FROM Account WHERE AccountID=:id")
    LiveData<Account> getLive(int id);

    @Query("SELECT count() > 0 FROM Account")
    boolean hasItems();

    @Query("SELECT TOTAL(Amount) FROM \"Transaction\" WHERE AccountAccountID=:accountId")
    double getBalance(int accountId);

    @Query("SELECT TOTAL(Amount) FROM \"Transaction\" WHERE AccountAccountID=:accountId AND IsConfirmed=1")
    LiveData<Double> getConfirmedBalance(int accountId);

    @Query("SELECT * FROM Account WHERE Name LIKE '%' || :name || '%' LIMIT 1")
    Account find(String name);

    @Query("SELECT DISTINCT \"Transaction\".AccountAccountID FROM \"Transaction\" JOIN \"Transaction\" AS OtherTransaction ON OtherTransaction.TransactionID=\"Transaction\".OtherTransactionTransactionID WHERE OtherTransaction.AccountAccountID=:accountId")
    List<Integer> getRelatedAccounts(int accountId);

    @Query("SELECT ConsiderBalance FROM Account WHERE AccountID=:accountId")
    boolean isConsidered(int accountId);

    @Query("SELECT * FROM Account LIMIT 1")
    Account first();

    @Query("SELECT * FROM AccountsGroup")
    LiveData<List<AccountsGroup>> getGroups();

    @Query("SELECT * FROM AccountsGroup WHERE AccountsGroupID=:id")
    AccountsGroup getGroup(int id);

    @Query("SELECT Account.* FROM AccountGroupPair INNER JOIN Account ON AccountGroupPair.AccountAccountID=Account.AccountID AND AccountGroupPair.ParentGroupAccountsGroupID=:groupId")
    List<Account> getGroupAccounts(int groupId);

    @Query("DELETE FROM AccountGroupPair WHERE ParentGroupAccountsGroupID=:groupId")
    void clearGroup(int groupId);

    @Query("SELECT * FROM Account WHERE CurrencyCurrencyID=:currencyId ORDER BY Name")
    List<Account> getAccountsWithCurrency(int currencyId);
}
