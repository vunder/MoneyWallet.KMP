package ru.alexeystarchikov.moneywallet.Dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import io.reactivex.Observable;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Budget;
import ru.alexeystarchikov.moneywallet.Models.BudgetAccount;
import ru.alexeystarchikov.moneywallet.Models.BudgetCategory;
import ru.alexeystarchikov.moneywallet.Models.BudgetProject;
import ru.alexeystarchikov.moneywallet.Models.BudgetReceiver;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.Transaction;

@Dao
public interface BudgetDao {

    @Insert
    long add(Budget budget);

    @Insert
    long add(BudgetCategory budgetCategory);

    @Insert
    long add(BudgetAccount budgetAccount);

    @Insert
    long add(BudgetProject budgetProject);

    @Insert
    long add(BudgetReceiver budgetReceiver);

    @Update
    void update(Budget budget);

    @Delete
    void remove(Budget budget);

    @Query("SELECT * FROM Budget WHERE BudgetID=:budgetId")
    Budget get(int budgetId);

    @Query("SELECT * FROM Budget WHERE BudgetID=:budgetId")
    LiveData<Budget> getLive(int budgetId);

    @Query("SELECT * FROM Budget")
    List<Budget> getAll();

    @Query("SELECT * FROM Budget")
    LiveData<List<Budget>> getAllObservable();

    @Query("SELECT Category.* FROM BudgetCategory INNER JOIN Category ON Category.CategoryID=BudgetCategory.CategoryCategoryID WHERE BudgetCategory.ParentBudgetBudgetID=:budgetId")
    List<Category> getCategories(int budgetId);

    @Query("SELECT Project.* FROM BudgetProject INNER JOIN Project ON Project.ProjectID=BudgetProject.ProjectProjectID WHERE BudgetProject.ParentBudgetBudgetID=:budgetId")
    List<Project> getProjects(int budgetId);

    @Query("SELECT Account.* FROM BudgetAccount INNER JOIN Account ON Account.AccountID=BudgetAccount.AccountAccountID WHERE BudgetAccount.ParentBudgetBudgetID=:budgetId")
    List<Account> getAccounts(int budgetId);

    @Query("SELECT Receiver.* FROM BudgetReceiver INNER JOIN Receiver ON Receiver.ReceiverID=BudgetReceiver.ReceiverReceiverID WHERE BudgetReceiver.ParentBudgetBudgetID=:budgetId")
    List<Receiver> getReceivers(int budgetId);

    @Query("DELETE FROM BudgetCategory WHERE ParentBudgetBudgetID=:budgetId AND CategoryCategoryID=:categoryId")
    void removeCategory(int budgetId, int categoryId);

    @Query("DELETE FROM BudgetAccount WHERE ParentBudgetBudgetID=:budgetId AND AccountAccountID=:accountId")
    void removeAccount(int budgetId, int accountId);

    @Query("DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=:budgetId AND ProjectProjectID=:projectId")
    void removeProject(int budgetId, int projectId);

    @Query("DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=:budgetId AND ProjectProjectID IS NULL")
    void removeEmptyProject(int budgetId);

    @Query("INSERT INTO BudgetProject (ParentBudgetBudgetID, ProjectProjectID) VALUES (:budgetId, NULL)")
    void addEmptyProject(int budgetId);

    @Query("DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=:budgetId AND ReceiverReceiverID=:receiverId")
    void removeReceiver(int budgetId, int receiverId);

    @Query("DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=:budgetId AND ReceiverReceiverID= IS NULL")
    void removeEmptyReceiver(int budgetId);

    @Query("INSERT INTO BudgetReceiver (ParentBudgetBudgetID, ReceiverReceiverID) VALUES (:budgetId, NULL)")
    void addEmptyReceiver(int budgetId);

    @Query("SELECT \"Transaction\".* FROM \"Transaction\" JOIN Account ON (\"Transaction\".AccountAccountID=Account.AccountID) WHERE (\"Transaction\".Date>=:startDate) AND (\"Transaction\".Date<:endDate) AND (Account.ConsiderBalance=1) AND (\"Transaction\".CategoryCategoryID IN (SELECT CategoryCategoryID FROM BudgetCategory WHERE ParentBudgetBudgetID=:budgetId)) UNION SELECT \"Transaction\".* FROM \"Transaction\" JOIN Split ON Split.ParentTransactionTransactionID=\"Transaction\".TransactionID JOIN Account ON (\"Transaction\".AccountAccountID=Account.AccountID) WHERE (\"Transaction\".Date>=:startDate) AND (\"Transaction\".Date<:endDate) AND (Account.ConsiderBalance=1) AND (Split.CategoryCategoryID IN (SELECT CategoryCategoryID FROM BudgetCategory WHERE ParentBudgetBudgetID=:budgetId))")
    LiveData<List<Transaction>> getBudgetTransactions(int budgetId, String startDate, String endDate);

}
