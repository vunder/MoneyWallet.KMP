package ru.alexeystarchikov.moneywallet.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.models.*
import ru.alexeystarchikov.moneywallet.models.Transaction

@Dao
abstract class BudgetDao {
    fun add(budget: Budget): Int {
        budget.id = lastBudgetId() + 1
        addBudget(budget)
        return budget.id
    }

    fun add(budgetCategory: BudgetCategory): Int {
        budgetCategory.id = lastBudgetCategoryId() + 1
        addBudgetCategory(budgetCategory)
        return budgetCategory.id
    }

    fun add(budgetAccount: BudgetAccount): Int {
        budgetAccount.id = lastBudgetAccountId() + 1
        addBudgetAccount(budgetAccount)
        return budgetAccount.id
    }

    fun add(budgetProject: BudgetProject): Int {
        budgetProject.id = lastBudgetProjectId() + 1
        addBudgetProject(budgetProject)
        return budgetProject.id
    }

    fun add(budgetReceiver: BudgetReceiver): Int {
        budgetReceiver.id = lastBudgetReceiverId() + 1
        addBudgetReceiver(budgetReceiver)
        return budgetReceiver.id
    }

    @Query("SELECT BudgetID from Budget ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastBudgetId(): Int

    @Insert
    protected abstract fun addBudget(budget: Budget)

    @Query("SELECT BudgetCategoryID from BudgetCategory ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastBudgetCategoryId(): Int

    @Insert
    protected abstract fun addBudgetCategory(budgetCategory: BudgetCategory)

    @Query("SELECT BudgetAccountID from BudgetAccount ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastBudgetAccountId(): Int

    @Insert
    protected abstract fun addBudgetAccount(budgetAccount: BudgetAccount)

    @Query("SELECT BudgetProjectID from BudgetProject ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastBudgetProjectId(): Int

    @Insert
    protected abstract fun addBudgetProject(budgetProject: BudgetProject)

    @Query("SELECT BudgetReceiverID from BudgetReceiver ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastBudgetReceiverId(): Int

    @Insert
    protected abstract fun addBudgetReceiver(budgetReceiver: BudgetReceiver)

    @Update
    abstract fun update(budget: Budget)

    @Delete
    abstract fun remove(budget: Budget)

    @Query("SELECT * FROM Budget WHERE BudgetID=:budgetId")
    abstract operator fun get(budgetId: Int): Budget?

    @Query("SELECT * FROM Budget WHERE BudgetID=:budgetId")
    abstract fun getLive(budgetId: Int): LiveData<Budget?>

    @get:Query("SELECT * FROM Budget")
    abstract val all: List<Budget>

    @get:Query("SELECT * FROM Budget")
    abstract val allObservable: Flow<List<Budget>>

    @Query("SELECT Category.* FROM BudgetCategory INNER JOIN Category ON Category.CategoryID=BudgetCategory.CategoryCategoryID WHERE BudgetCategory.ParentBudgetBudgetID=:budgetId")
    abstract fun getCategories(budgetId: Int): List<Category>

    @Query("SELECT Project.* FROM BudgetProject INNER JOIN Project ON Project.ProjectID=BudgetProject.ProjectProjectID WHERE BudgetProject.ParentBudgetBudgetID=:budgetId")
    abstract fun getProjects(budgetId: Int): MutableList<Project?>

    @Query("SELECT COUNT(*)>0 FROM BudgetProject WHERE BudgetProject.ParentBudgetBudgetID=:budgetId AND BudgetProject.ProjectProjectID IS NULL")
    abstract fun hasNullProject(budgetId: Int): Boolean

    @Query("SELECT Account.* FROM BudgetAccount INNER JOIN Account ON Account.AccountID=BudgetAccount.AccountAccountID WHERE BudgetAccount.ParentBudgetBudgetID=:budgetId")
    abstract fun getAccounts(budgetId: Int): List<Account>

    @Query("SELECT Receiver.* FROM BudgetReceiver INNER JOIN Receiver ON Receiver.ReceiverID=BudgetReceiver.ReceiverReceiverID WHERE BudgetReceiver.ParentBudgetBudgetID=:budgetId")
    abstract fun getReceivers(budgetId: Int): MutableList<Receiver?>

    @Query("SELECT COUNT(*)>0 FROM BudgetReceiver WHERE BudgetReceiver.ParentBudgetBudgetID=:budgetId AND BudgetReceiver.ReceiverReceiverID IS NULL")
    abstract fun hasNullReceiver(budgetId: Int): Boolean

    @Query("DELETE FROM BudgetCategory WHERE ParentBudgetBudgetID=:budgetId AND CategoryCategoryID=:categoryId")
    abstract fun removeCategory(budgetId: Int, categoryId: Int)

    @Query("DELETE FROM BudgetAccount WHERE ParentBudgetBudgetID=:budgetId AND AccountAccountID=:accountId")
    abstract fun removeAccount(budgetId: Int, accountId: Int)

    @Query("DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=:budgetId AND ProjectProjectID=:projectId")
    abstract fun removeProject(budgetId: Int, projectId: Int)

    @Query("DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=:budgetId AND ProjectProjectID IS NULL")
    abstract fun removeEmptyProject(budgetId: Int)

    @Query("DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=:budgetId AND ReceiverReceiverID=:receiverId")
    abstract fun removeReceiver(budgetId: Int, receiverId: Int)

    @Query("DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=:budgetId AND ReceiverReceiverID IS NULL")
    abstract fun removeEmptyReceiver(budgetId: Int)

    @RawQuery(observedEntities = [Transaction::class])
    abstract fun getBudgetTransactions(query: SupportSQLiteQuery?): LiveData<List<Transaction>>
}
