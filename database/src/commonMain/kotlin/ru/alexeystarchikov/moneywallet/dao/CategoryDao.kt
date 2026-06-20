package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.ColumnTypeConverters
import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.RawQuery
import androidx.room3.RoomRawQuery
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import kotlin.uuid.Uuid

@Dao
interface CategoryDao {
    @Insert
    suspend fun add(category: Category)

    @Update
    suspend fun update(category: Category)

    @Delete
    suspend fun delete(category: Category)

    @get:Query("SELECT * FROM Category ORDER BY IsIncome DESC, FullName")
    val all: Flow<List<Category>>

    @RawQuery(observedEntities = [Category::class])
    fun getAllFts(query: RoomRawQuery): Flow<List<Category>>

    fun getAll(query: String): Flow<List<Category>> {
        if (query.isBlank()) return all
        return getAllFts(
            RoomRawQuery(
                "SELECT Category.* FROM Category INNER JOIN CategoryFts ON Category.CategoryID = CategoryFts.id WHERE CategoryFts MATCH ? ORDER BY Category.IsIncome DESC, Category.FullName"
            ) { it.bindText(1, query) }
        )
    }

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
    fun getStructured(): Flow<List<CategoryWithLevel>>

    @Query("SELECT * FROM Category WHERE CategoryID=:id")
    fun getFlow(id: Uuid?): Flow<Category?>

    @Query("SELECT * FROM Category WHERE CategoryID IN (:ids)")
    fun getList(ids: List<Uuid>): Flow<List<Category>>

    @Query("SELECT * FROM Category WHERE ParentCategoryCategoryID=:categoryId ORDER BY Name")
    suspend fun getSubcategories(categoryId: Uuid): List<Category>

    @RawQuery(observedEntities = [Category::class])
    suspend fun query(query: RoomRawQuery): List<Category>

    @Query(
        """
        SELECT Category.* FROM
        (
            SELECT category, SUM(count) AS count FROM
            (
                SELECT CategoryCategoryID AS category, COUNT() AS count FROM `Transaction` WHERE (Date > :date) AND (NOT category IS NULL) GROUP BY category
                UNION ALL
                SELECT Split.CategoryCategoryID AS category, COUNT() AS count FROM Split INNER JOIN `Transaction` ON (`Transaction`.TransactionID=Split.ParentTransactionTransactionID) AND (`Transaction`.Date > :date) WHERE (NOT category IS NULL) GROUP BY category
            )
            GROUP BY category
            ORDER BY count DESC
        )
        INNER JOIN Category ON Category.CategoryID=category
        LIMIT :topLimit

"""
    )
    @ColumnTypeConverters(DateTypeConverter::class)
    suspend fun getTopFrequentCategories(date: LocalDateTime, topLimit: Int): List<Category>

    @Query("WITH RECURSIVE category_levels(n, Level) AS (SELECT CategoryID, 0 AS Level FROM Category WHERE ParentCategoryCategoryID IS NULL UNION ALL SELECT CategoryID, category_levels.Level+1 FROM Category JOIN category_levels ON Category.ParentCategoryCategoryID=category_levels.n) select Level from category_levels where category_levels.n=:categoryId")
    @ColumnTypeConverters(UUIDTypeConverter::class)
    suspend fun getLevel(categoryId: Uuid): Int
}
