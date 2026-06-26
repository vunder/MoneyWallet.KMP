package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.ColumnTypeConverters
import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.pojo.HistBudget
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetAccount
import ru.alexeystarchikov.moneywallet.models.BudgetCategory
import ru.alexeystarchikov.moneywallet.models.BudgetEditHistoryConverter
import ru.alexeystarchikov.moneywallet.models.BudgetProject
import ru.alexeystarchikov.moneywallet.models.BudgetReceiver
import ru.alexeystarchikov.moneywallet.models.BudgetTag
import ru.alexeystarchikov.moneywallet.models.BudgetTypeTypeConverter
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.HistoryBudget
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetAccount
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetCategory
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetProject
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetReceiver
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetTag
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import kotlin.uuid.Uuid

@Dao
interface BudgetDao {
    @Query("DELETE FROM BudgetTag WHERE ParentBudgetId=:budgetId AND TagId IN (SELECT Id FROM Tags WHERE Name=:tag)")
    @ColumnTypeConverters(UUIDTypeConverter::class)
    suspend fun removeTag(budgetId: Uuid, tag: String)

    @Query("INSERT INTO BudgetTag (Id, ParentBudgetId, TagId) VALUES(:id, :budgetId, (SELECT Id FROM Tags WHERE Name=:tag))")
    suspend fun addTag(id: Uuid, budgetId: Uuid, tag: String)

    @Insert
    suspend fun addBudget(budget: Budget)

    @Insert
    suspend fun addBudgetHistory(entity: HistoryBudget)

    @Insert
    suspend fun addBudgetAccountHistory(entity: HistoryBudgetAccount)

    @Insert
    suspend fun addBudgetCategoryHistory(entity: HistoryBudgetCategory)

    @Insert
    suspend fun addBudgetProjectHistory(entity: HistoryBudgetProject)

    @Insert
    suspend fun addBudgetReceiverHistory(entity: HistoryBudgetReceiver)

    @Insert
    suspend fun addBudgetTagHistory(entity: HistoryBudgetTag)

    @Insert
    suspend fun addBudgetCategory(budgetCategory: BudgetCategory)

    @Insert
    suspend fun addBudgetAccount(budgetAccount: BudgetAccount)

    @Insert
    suspend fun addBudgetProject(budgetProject: BudgetProject)

    @Insert
    suspend fun addBudgetReceiver(budgetReceiver: BudgetReceiver)

    @Insert
    suspend fun addBudgetTag(budgetTag: BudgetTag)

    @Update
    suspend fun update(budget: Budget)

    @Delete
    suspend fun remove(budget: Budget)

    @Query("UPDATE Budget SET Balance=null, BalanceLastUpdate = null")
    suspend fun resetBudgetsBalance()

    @Query("SELECT * FROM Budget WHERE BudgetID=:budgetId")
    fun getLive(budgetId: Uuid): Flow<Budget?>

    @get:Query("SELECT * FROM Budget")
    val allObservable: Flow<List<Budget>>

    @Query(
        """
        SELECT * FROM Budget
        WHERE NOT EXISTS (
            SELECT 1
            FROM BudgetAccount
            WHERE BudgetAccount.ParentBudgetBudgetID = Budget.BudgetID
        )
        OR EXISTS (
            SELECT 1
            FROM BudgetAccount
            WHERE BudgetAccount.ParentBudgetBudgetID = Budget.BudgetID
              AND BudgetAccount.AccountAccountID = :accountId
        )
    """
    )
    fun getProjectionBudgetsForAccount(accountId: Uuid): Flow<List<Budget>>

    @Query("SELECT Category.* FROM BudgetCategory INNER JOIN Category ON Category.CategoryID=BudgetCategory.CategoryCategoryID WHERE BudgetCategory.ParentBudgetBudgetID=:budgetId")
    suspend fun getCategories(budgetId: Uuid): List<Category>

    @Query("SELECT Project.* FROM BudgetProject INNER JOIN Project ON Project.ProjectID=BudgetProject.ProjectProjectID WHERE BudgetProject.ParentBudgetBudgetID=:budgetId AND BudgetProject.BudgetProjectID IS NOT NULL")
    suspend fun getProjects(budgetId: Uuid): List<Project>

    @Query("SELECT COUNT(*)>0 FROM BudgetProject WHERE BudgetProject.ParentBudgetBudgetID=:budgetId AND BudgetProject.ProjectProjectID IS NULL")
    suspend fun hasNullProject(budgetId: Uuid): Boolean

    @Query("SELECT Account.* FROM BudgetAccount INNER JOIN Account ON Account.AccountID=BudgetAccount.AccountAccountID WHERE BudgetAccount.ParentBudgetBudgetID=:budgetId")
    suspend fun getAccounts(budgetId: Uuid): List<Account>

    @Query("SELECT Receiver.* FROM BudgetReceiver INNER JOIN Receiver ON Receiver.ReceiverID=BudgetReceiver.ReceiverReceiverID WHERE BudgetReceiver.ParentBudgetBudgetID=:budgetId AND BudgetReceiver.BudgetReceiverID IS NOT NULL")
    suspend fun getReceivers(budgetId: Uuid): List<Receiver>

    @Query("SELECT COUNT(*)>0 FROM BudgetReceiver WHERE ParentBudgetBudgetID=:budgetId AND ReceiverReceiverID IS NULL")
    suspend fun hasNullReceiver(budgetId: Uuid): Boolean

    @Query("SELECT Tags.Name FROM BudgetTag INNER JOIN Tags ON Tags.Id=BudgetTag.TagId WHERE BudgetTag.ParentBudgetId=:budgetId")
    suspend fun getTags(budgetId: Uuid): List<String>

    @Query("SELECT TagId FROM BudgetTag WHERE BudgetTag.ParentBudgetId=:budgetId")
    suspend fun getTagIds(budgetId: Uuid): List<Uuid>

    @Query("DELETE FROM BudgetCategory WHERE ParentBudgetBudgetID=:budgetId AND CategoryCategoryID=:categoryId")
    suspend fun removeCategory(budgetId: Uuid, categoryId: Uuid)

    @Query("DELETE FROM BudgetAccount WHERE ParentBudgetBudgetID=:budgetId AND AccountAccountID=:accountId")
    suspend fun removeAccount(budgetId: Uuid, accountId: Uuid)

    @Query("DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=:budgetId AND ProjectProjectID=:projectId")
    suspend fun removeProject(budgetId: Uuid, projectId: Uuid?)

    @Query("DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=:budgetId AND ProjectProjectID IS NULL")
    suspend fun removeEmptyProject(budgetId: Uuid)

    @Query("DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=:budgetId AND ReceiverReceiverID=:receiverId")
    suspend fun removeReceiver(budgetId: Uuid, receiverId: Uuid?)

    @Query("DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=:budgetId AND ReceiverReceiverID IS NULL")
    suspend fun removeEmptyReceiver(budgetId: Uuid)

    @Transaction
    @Query("select * from HistoryBudget")
    suspend fun history(): List<HistBudget>

    @ColumnTypeConverters(
        UUIDTypeConverter::class,
        DateTypeConverter::class,
        BudgetTypeTypeConverter::class,
        BudgetEditHistoryConverter::class,
        BigDecimalTypeConverter::class
    )
    @Query(
        """
        SELECT * FROM (
            SELECT * FROM HistoryBudget WHERE BudgetId=:budgetId AND date(EditDate)<=date(:date) ORDER BY EditDate DESC LIMIT 1
        )
        UNION
        SELECT * FROM (
            SELECT * FROM HistoryBudget WHERE BudgetId=:budgetId ORDER BY EditDate ASC LIMIT 1
        )
        ORDER BY EditDate DESC LIMIT 1
    """
    )
    suspend fun changes(budgetId: Uuid, date: LocalDateTime): HistoryBudget?
}
