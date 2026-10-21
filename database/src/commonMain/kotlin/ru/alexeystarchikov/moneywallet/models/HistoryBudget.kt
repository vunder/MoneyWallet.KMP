package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.uuid.Uuid

@Entity(
    tableName = "HistoryBudget",
    indices = [
        Index(name = "HistoryBudgetBudgetIdIndex", value = ["BudgetId"])
    ]
)
@ColumnTypeConverters(
    DateTypeConverter::class,
    BudgetTypeTypeConverter::class,
    BudgetEditHistoryConverter::class,
    BigDecimalTypeConverter::class
)
data class HistoryBudget(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    val id: Uuid = emptyGuid(),

    @ColumnInfo(name = "EditMode")
    val editMode: BudgetEditHistory = BudgetEditHistory.Create,

    @ColumnInfo(name = "EditDate")
    val editDate: LocalDateTime? = null,

    @ColumnInfo(name = "BudgetId")
    var budgetId: Uuid,

    @ColumnInfo(name = "Name")
    val name: String = "",

    @ColumnInfo(name = "Type")
    val type: BudgetType = BudgetType.Monthly,

    @ColumnInfo(name = "AmountLimit")
    val limit: BigDecimal = BigDecimal.zero(),

    @ColumnInfo(name = "StartDate")
    val startDate: Int? = null,

    @ColumnInfo(name = "EndDate")
    val endDate: Int? = null,

    @ColumnInfo(name = "PeriodStart")
    val periodStart: LocalDateTime? = null,

    @ColumnInfo(name = "PeriodEnd")
    val periodEnd: LocalDateTime? = null
) : SyncModel() {
    companion object {
        fun budgetCreated(budget: Budget, now: LocalDateTime = currentLocalDateTime()) = HistoryBudget(
            id = Uuid.new(),
            editMode = BudgetEditHistory.Create,
            editDate = now,
            budgetId = budget.id,
            name = budget.name,
            type = budget.type,
            limit = budget.limit,
            startDate = budget.startDate,
            endDate = budget.endDate,
            periodStart = budget.periodStart,
            periodEnd = budget.periodEnd
        )

        fun budgetUpdated(budget: Budget, now: LocalDateTime = currentLocalDateTime()) = HistoryBudget(
            id = Uuid.new(),
            editMode = BudgetEditHistory.Update,
            editDate = now,
            budgetId = budget.id,
            name = budget.name,
            type = budget.type,
            limit = budget.limit,
            startDate = budget.startDate,
            endDate = budget.endDate,
            periodStart = budget.periodStart,
            periodEnd = budget.periodEnd
        )

        fun budgetDeleted(budget: Budget, now: LocalDateTime = currentLocalDateTime()) = HistoryBudget(
            id = Uuid.new(),
            editMode = BudgetEditHistory.Delete,
            editDate = now,
            budgetId = budget.id,
            name = budget.name,
            type = budget.type,
            limit = budget.limit,
            startDate = budget.startDate,
            endDate = budget.endDate,
            periodStart = budget.periodStart,
            periodEnd = budget.periodEnd
        )
    }
}
