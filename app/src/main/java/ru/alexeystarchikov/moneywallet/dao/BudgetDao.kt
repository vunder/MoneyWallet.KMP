package ru.alexeystarchikov.moneywallet.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.*
import java.util.*

@Dao
abstract class BudgetDao {
    fun add(budget: Budget) {
        budget.id = UUID.randomUUID()
        addBudget(budget)
    }

    fun add(budgetCategory: BudgetCategory) {
        budgetCategory.id = UUID.randomUUID()
        addBudgetCategory(budgetCategory)
    }

    fun add(budgetAccount: BudgetAccount) {
        budgetAccount.id = UUID.randomUUID()
        addBudgetAccount(budgetAccount)
    }

    fun add(budgetProject: BudgetProject) {
        budgetProject.id = UUID.randomUUID()
        addBudgetProject(budgetProject)
    }

    fun add(budgetReceiver: BudgetReceiver) {
        budgetReceiver.id = UUID.randomUUID()
        addBudgetReceiver(budgetReceiver)
    }

    fun addTag(budgetId: UUID, tag: String) =
        addTagInternal(UUID.randomUUID(), budgetId, tag)

    @Query("DELETE FROM BudgetTag WHERE ParentBudgetId=:budgetId AND TagId IN (SELECT Id FROM Tags WHERE Name=:tag)")
    abstract fun removeTag(budgetId: UUID, tag: String)

    @Query("INSERT INTO BudgetTag (Id, ParentBudgetId, TagId) VALUES(:id, :budgetId, (SELECT Id FROM Tags WHERE Name=:tag))")
    protected abstract fun addTagInternal(id: UUID, budgetId: UUID, tag: String)

    @Insert
    protected abstract fun addBudget(budget: Budget)

    @Insert
    protected abstract fun addBudgetCategory(budgetCategory: BudgetCategory)

    @Insert
    protected abstract fun addBudgetAccount(budgetAccount: BudgetAccount)

    @Insert
    protected abstract fun addBudgetProject(budgetProject: BudgetProject)

    @Insert
    protected abstract fun addBudgetReceiver(budgetReceiver: BudgetReceiver)

    @Insert
    protected abstract fun addBudgetTag(budgetTag: BudgetTag)

    @Update
    abstract fun update(budget: Budget)

    @Delete
    abstract fun remove(budget: Budget)

    @Query("SELECT * FROM Budget WHERE BudgetID=:budgetId")
    abstract operator fun get(budgetId: UUID): Budget?

    @Query("SELECT * FROM Budget WHERE BudgetID=:budgetId")
    abstract fun getLive(budgetId: UUID): Flow<Budget?>

    @get:Query("SELECT * FROM Budget")
    abstract val all: List<Budget>

    @get:Query("SELECT * FROM Budget")
    abstract val allObservable: Flow<List<Budget>>

    @Query("SELECT Category.* FROM BudgetCategory INNER JOIN Category ON Category.CategoryID=BudgetCategory.CategoryCategoryID WHERE BudgetCategory.ParentBudgetBudgetID=:budgetId")
    abstract fun getCategories(budgetId: UUID): List<Category>

    @Query("SELECT Project.* FROM BudgetProject INNER JOIN Project ON Project.ProjectID=BudgetProject.ProjectProjectID WHERE BudgetProject.ParentBudgetBudgetID=:budgetId")
    abstract fun getProjects(budgetId: UUID): List<Project?>

    @Query("SELECT COUNT(*)>0 FROM BudgetProject WHERE BudgetProject.ParentBudgetBudgetID=:budgetId AND BudgetProject.ProjectProjectID IS NULL")
    abstract fun hasNullProject(budgetId: UUID): Boolean

    @Query("SELECT Account.* FROM BudgetAccount INNER JOIN Account ON Account.AccountID=BudgetAccount.AccountAccountID WHERE BudgetAccount.ParentBudgetBudgetID=:budgetId")
    abstract fun getAccounts(budgetId: UUID): List<Account>

    @Query("SELECT Receiver.* FROM BudgetReceiver INNER JOIN Receiver ON Receiver.ReceiverID=BudgetReceiver.ReceiverReceiverID WHERE BudgetReceiver.ParentBudgetBudgetID=:budgetId")
    abstract fun getReceivers(budgetId: UUID): List<Receiver?>

    @Query("SELECT COUNT(*)>0 FROM BudgetReceiver WHERE BudgetReceiver.ParentBudgetBudgetID=:budgetId AND BudgetReceiver.ReceiverReceiverID IS NULL")
    abstract fun hasNullReceiver(budgetId: UUID): Boolean

    @Query("SELECT Tags.Name FROM BudgetTag INNER JOIN Tags ON Tags.Id=BudgetTag.TagId WHERE BudgetTag.ParentBudgetId=:budgetId")
    abstract fun getTags(budgetId: UUID): List<String>

    @Query("DELETE FROM BudgetCategory WHERE ParentBudgetBudgetID=:budgetId AND CategoryCategoryID=:categoryId")
    abstract fun removeCategory(budgetId: UUID, categoryId: UUID)

    @Query("DELETE FROM BudgetAccount WHERE ParentBudgetBudgetID=:budgetId AND AccountAccountID=:accountId")
    abstract fun removeAccount(budgetId: UUID, accountId: UUID)

    @Query("DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=:budgetId AND ProjectProjectID=:projectId")
    abstract fun removeProject(budgetId: UUID, projectId: UUID?)

    @Query("DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=:budgetId AND ProjectProjectID IS NULL")
    abstract fun removeEmptyProject(budgetId: UUID)

    @Query("DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=:budgetId AND ReceiverReceiverID=:receiverId")
    abstract fun removeReceiver(budgetId: UUID, receiverId: UUID?)

    @Query("DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=:budgetId AND ReceiverReceiverID IS NULL")
    abstract fun removeEmptyReceiver(budgetId: UUID)
}
