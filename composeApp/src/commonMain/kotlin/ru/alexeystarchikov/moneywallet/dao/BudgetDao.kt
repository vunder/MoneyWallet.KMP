package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomRawQuery
import androidx.room.TypeConverters
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetAccount
import ru.alexeystarchikov.moneywallet.models.BudgetCategory
import ru.alexeystarchikov.moneywallet.models.BudgetProject
import ru.alexeystarchikov.moneywallet.models.BudgetReceiver
import ru.alexeystarchikov.moneywallet.models.BudgetTag
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import kotlin.uuid.Uuid

@Dao
abstract class BudgetDao {
    fun add(budget: Budget) {
        budget.id = Uuid.new()
        addBudget(budget)
    }

    fun add(budgetCategory: BudgetCategory) {
        budgetCategory.id = Uuid.new()
        addBudgetCategory(budgetCategory)
    }

    fun add(budgetAccount: BudgetAccount) {
        budgetAccount.id = Uuid.new()
        addBudgetAccount(budgetAccount)
    }

    fun add(budgetProject: BudgetProject) {
        budgetProject.id = Uuid.new()
        addBudgetProject(budgetProject)
    }

    fun add(budgetReceiver: BudgetReceiver) {
        budgetReceiver.id = Uuid.new()
        addBudgetReceiver(budgetReceiver)
    }

    fun addTag(budgetId: Uuid, tag: String) =
        addTagInternal(Uuid.new(), budgetId, tag)

    @Query("DELETE FROM BudgetTag WHERE ParentBudgetId=:budgetId AND TagId IN (SELECT Id FROM Tags WHERE Name=:tag)")
    @TypeConverters(UUIDTypeConverter::class)
    abstract fun removeTag(budgetId: Uuid, tag: String)

    @Query("INSERT INTO BudgetTag (Id, ParentBudgetId, TagId) VALUES(:id, :budgetId, (SELECT Id FROM Tags WHERE Name=:tag))")
    protected abstract fun addTagInternal(id: Uuid, budgetId: Uuid, tag: String)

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
    abstract suspend fun update(budget: Budget)

    @Delete
    abstract fun remove(budget: Budget)

    @Query("UPDATE Budget SET Balance=null, BalanceLastUpdate = null")
    abstract suspend fun resetBudgetsBalance()

    @Query("SELECT * FROM Budget WHERE BudgetID=:budgetId")
    abstract operator fun get(budgetId: Uuid): Budget?

    @Query("SELECT * FROM Budget WHERE BudgetID=:budgetId")
    abstract fun getLive(budgetId: Uuid): Flow<Budget?>

    @get:Query("SELECT * FROM Budget")
    abstract val all: List<Budget>

    @get:Query("SELECT * FROM Budget")
    abstract val allObservable: Flow<List<Budget>>

    @Query("SELECT Category.* FROM BudgetCategory INNER JOIN Category ON Category.CategoryID=BudgetCategory.CategoryCategoryID WHERE BudgetCategory.ParentBudgetBudgetID=:budgetId")
    abstract suspend fun getCategories(budgetId: Uuid): List<Category>

    @Query("SELECT Project.* FROM BudgetProject INNER JOIN Project ON Project.ProjectID=BudgetProject.ProjectProjectID WHERE BudgetProject.ParentBudgetBudgetID=:budgetId AND BudgetProject.BudgetProjectID IS NOT NULL")
    abstract suspend fun getProjects(budgetId: Uuid): List<Project>

    @Query("SELECT COUNT(*)>0 FROM BudgetProject WHERE BudgetProject.ParentBudgetBudgetID=:budgetId AND BudgetProject.ProjectProjectID IS NULL")
    abstract suspend fun hasNullProject(budgetId: Uuid): Boolean

    @Query("SELECT Account.* FROM BudgetAccount INNER JOIN Account ON Account.AccountID=BudgetAccount.AccountAccountID WHERE BudgetAccount.ParentBudgetBudgetID=:budgetId")
    abstract suspend fun getAccounts(budgetId: Uuid): List<Account>

    @Query("SELECT Receiver.* FROM BudgetReceiver INNER JOIN Receiver ON Receiver.ReceiverID=BudgetReceiver.ReceiverReceiverID WHERE BudgetReceiver.ParentBudgetBudgetID=:budgetId AND BudgetReceiver.BudgetReceiverID IS NOT NULL")
    abstract suspend fun getReceivers(budgetId: Uuid): List<Receiver>

    @Query("SELECT COUNT(*)>0 FROM BudgetReceiver WHERE BudgetReceiver.ParentBudgetBudgetID=:budgetId AND BudgetReceiver.ReceiverReceiverID IS NULL")
    abstract suspend fun hasNullReceiver(budgetId: Uuid): Boolean

    @Query("SELECT Tags.Name FROM BudgetTag INNER JOIN Tags ON Tags.Id=BudgetTag.TagId WHERE BudgetTag.ParentBudgetId=:budgetId")
    abstract fun getTags(budgetId: Uuid): List<String>

    @Query("DELETE FROM BudgetCategory WHERE ParentBudgetBudgetID=:budgetId AND CategoryCategoryID=:categoryId")
    abstract fun removeCategory(budgetId: Uuid, categoryId: Uuid)

    @Query("DELETE FROM BudgetAccount WHERE ParentBudgetBudgetID=:budgetId AND AccountAccountID=:accountId")
    abstract fun removeAccount(budgetId: Uuid, accountId: Uuid)

    @Query("DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=:budgetId AND ProjectProjectID=:projectId")
    abstract fun removeProject(budgetId: Uuid, projectId: Uuid?)

    @Query("DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=:budgetId AND ProjectProjectID IS NULL")
    abstract fun removeEmptyProject(budgetId: Uuid)

    @Query("DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=:budgetId AND ReceiverReceiverID=:receiverId")
    abstract fun removeReceiver(budgetId: Uuid, receiverId: Uuid?)

    @Query("DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=:budgetId AND ReceiverReceiverID IS NULL")
    abstract fun removeEmptyReceiver(budgetId: Uuid)

    @RawQuery
    internal abstract fun exec(query: RoomRawQuery): Int
}
