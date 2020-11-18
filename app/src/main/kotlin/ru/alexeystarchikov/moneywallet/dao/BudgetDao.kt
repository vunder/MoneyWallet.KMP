package ru.alexeystarchikov.moneywallet.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteQuery
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.models.*
import ru.alexeystarchikov.moneywallet.models.Transaction

@Dao
interface BudgetDao {
    @Insert
    fun add(budget: Budget): Long

    @Insert
    fun add(budgetCategory: BudgetCategory): Long

    @Insert
    fun add(budgetAccount: BudgetAccount): Long

    @Insert
    fun add(budgetProject: BudgetProject): Long

    @Insert
    fun add(budgetReceiver: BudgetReceiver): Long

    @Update
    fun update(budget: Budget)

    @Delete
    fun remove(budget: Budget)

    @Query("SELECT * FROM Budget WHERE BudgetID=:budgetId")
    operator fun get(budgetId: Int): Budget?

    @Query("SELECT * FROM Budget WHERE BudgetID=:budgetId")
    fun getLive(budgetId: Int): LiveData<Budget?>

    @get:Query("SELECT * FROM Budget")
    val all: List<Budget>

    @get:Query("SELECT * FROM Budget")
    val allObservable: LiveData<List<Budget>>

    @Query("SELECT Category.* FROM BudgetCategory INNER JOIN Category ON Category.CategoryID=BudgetCategory.CategoryCategoryID WHERE BudgetCategory.ParentBudgetBudgetID=:budgetId")
    fun getCategories(budgetId: Int): List<Category>

    @Query("SELECT Project.* FROM BudgetProject INNER JOIN Project ON Project.ProjectID=BudgetProject.ProjectProjectID WHERE BudgetProject.ParentBudgetBudgetID=:budgetId")
    fun getProjects(budgetId: Int): MutableList<Project?>

    @Query("SELECT COUNT(*)>0 FROM BudgetProject WHERE BudgetProject.ParentBudgetBudgetID=:budgetId AND BudgetProject.ProjectProjectID IS NULL")
    fun hasNullProject(budgetId: Int): Boolean

    @Query("SELECT Account.* FROM BudgetAccount INNER JOIN Account ON Account.AccountID=BudgetAccount.AccountAccountID WHERE BudgetAccount.ParentBudgetBudgetID=:budgetId")
    fun getAccounts(budgetId: Int): List<Account>

    @Query("SELECT Receiver.* FROM BudgetReceiver INNER JOIN Receiver ON Receiver.ReceiverID=BudgetReceiver.ReceiverReceiverID WHERE BudgetReceiver.ParentBudgetBudgetID=:budgetId")
    fun getReceivers(budgetId: Int): MutableList<Receiver?>

    @Query("SELECT COUNT(*)>0 FROM BudgetReceiver WHERE BudgetReceiver.ParentBudgetBudgetID=:budgetId AND BudgetReceiver.ReceiverReceiverID IS NULL")
    fun hasNullReceiver(budgetId: Int): Boolean

    @Query("DELETE FROM BudgetCategory WHERE ParentBudgetBudgetID=:budgetId AND CategoryCategoryID=:categoryId")
    fun removeCategory(budgetId: Int, categoryId: Int)

    @Query("DELETE FROM BudgetAccount WHERE ParentBudgetBudgetID=:budgetId AND AccountAccountID=:accountId")
    fun removeAccount(budgetId: Int, accountId: Int)

    @Query("DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=:budgetId AND ProjectProjectID=:projectId")
    fun removeProject(budgetId: Int, projectId: Int)

    @Query("DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=:budgetId AND ProjectProjectID IS NULL")
    fun removeEmptyProject(budgetId: Int)

    @Query("INSERT INTO BudgetProject (ParentBudgetBudgetID, ProjectProjectID, SyncId) VALUES (:budgetId, NULL, (" + DatabaseHelper.newGuidSql + "))")
    fun addEmptyProject(budgetId: Int)

    @Query("DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=:budgetId AND ReceiverReceiverID=:receiverId")
    fun removeReceiver(budgetId: Int, receiverId: Int)

    @Query("DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=:budgetId AND ReceiverReceiverID IS NULL")
    fun removeEmptyReceiver(budgetId: Int)

    @Query("INSERT INTO BudgetReceiver (ParentBudgetBudgetID, ReceiverReceiverID, SyncId) VALUES (:budgetId, NULL, (" + DatabaseHelper.newGuidSql + "))")
    fun addEmptyReceiver(budgetId: Int)

    @RawQuery(observedEntities = [Transaction::class])
    fun getBudgetTransactions(query: SupportSQLiteQuery?): LiveData<List<Transaction>>
}
