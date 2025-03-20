package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomRawQuery
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import kotlin.uuid.Uuid

@Dao
abstract class CategoryDao {
    suspend fun add(category: Category) {
        category.id = Uuid.new()
        addCategory(category)
    }

    @Insert
    protected abstract suspend fun addCategory(category: Category)

    @Update
    abstract suspend fun update(category: Category)

    @Delete
    abstract suspend fun delete(category: Category)

    @get:Query("SELECT * FROM Category ORDER BY IsIncome DESC, FullName")
    abstract val all: Flow<List<Category>>

    @Query("SELECT * FROM Category WHERE FullName LIKE '%' || :query || '%' ORDER BY IsIncome DESC, FullName")
    abstract fun getAll(query: String): Flow<List<Category>>

    @Query(
        "WITH RECURSIVE\n" +
                "  category_levels(n, Level) AS (\n" +
                "    SELECT CategoryID, 0 AS Level FROM Category WHERE ParentCategoryCategoryID IS NULL\n" +
                "    UNION ALL\n" +
                "    SELECT CategoryID, category_levels.Level+1 FROM Category JOIN category_levels ON Category.ParentCategoryCategoryID=category_levels.n\n" +
                "  )\n" +
                "\n" +
                "SELECT Level, Category.* FROM category_levels\n" +
                "JOIN Category ON Category.CategoryID=category_levels.n\n" +
//                "WHERE Category.FullName LIKE '%' || :query || '%'\n" +
                "ORDER BY Category.IsIncome DESC, Category.FullName"
    )
    abstract fun getStructured(): Flow<List<CategoryWithLevel>>

    @Query("SELECT * FROM Category WHERE CategoryID=:id")
    abstract fun getFlow(id: Uuid?): Flow<Category?>

    @Query("SELECT * FROM Category WHERE CategoryID IN (:ids)")
    abstract fun getList(ids: List<Uuid>): Flow<List<Category>>

    @Query("SELECT * FROM Category WHERE ParentCategoryCategoryID=:categoryId ORDER BY Name")
    abstract suspend fun getSubcategories(categoryId: Uuid): List<Category>

    @RawQuery(observedEntities = [Category::class])
    abstract suspend fun query(query: RoomRawQuery): List<Category>

    suspend fun getTopFrequentCategories(topLimit: Int): List<Category> {
        val query = "SELECT Category.* FROM " +
                "(" +
                "SELECT category, SUM(count) AS count FROM " +
                "(" +
                "SELECT CategoryCategoryID AS category, COUNT() AS count FROM `Transaction` WHERE (Date > ?) AND (NOT category IS NULL) GROUP BY category " +
                "UNION ALL " +
                "SELECT Split.CategoryCategoryID AS category, COUNT() AS count FROM Split INNER JOIN `Transaction` ON (`Transaction`.TransactionID=Split.ParentTransactionTransactionID) AND (`Transaction`.Date > ?) WHERE (NOT category IS NULL) GROUP BY category " +
                ") " +
                "GROUP BY category " +
                "ORDER BY count DESC " +
                ") " +
                "INNER JOIN Category ON Category.CategoryID=category " +
                "LIMIT " + topLimit
        val calendar = currentLocalDateTime().let {
            it.date.minus(90, DateTimeUnit.DAY).atTime(it.time)
        }
        return query(
            RoomRawQuery(query) {
                it.bindText(1, DateTypeConverter.toString(calendar))
                it.bindText(2, DateTypeConverter.toString(calendar))
            }
        )
    }

    @Query("WITH RECURSIVE category_levels(n, Level) AS (SELECT CategoryID, 0 AS Level FROM Category WHERE ParentCategoryCategoryID IS NULL UNION ALL SELECT CategoryID, category_levels.Level+1 FROM Category JOIN category_levels ON Category.ParentCategoryCategoryID=category_levels.n) select Level from category_levels where category_levels.n=:categoryId")
    abstract suspend fun getLevel(categoryId: Uuid): Int
}
