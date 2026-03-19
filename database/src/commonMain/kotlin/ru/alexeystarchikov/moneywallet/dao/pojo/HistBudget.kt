package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.HistoryBudget
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetAccount
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetCategory
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetProject
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetReceiver
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetTag
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.Tag

class HistBudget {
    @Embedded
    lateinit var budget: HistoryBudget

    @Relation(
        parentColumn = "Id",
        entityColumn = "AccountID",
        associateBy = Junction(
            HistoryBudgetAccount::class,
            parentColumn = "HistoryBudgetId",
            entityColumn = "AccountId"
        )
    )
    lateinit var accounts: List<Account>

    @Relation(
        parentColumn = "Id",
        entityColumn = "CategoryID",
        associateBy = Junction(
            HistoryBudgetCategory::class,
            parentColumn = "HistoryBudgetId",
            entityColumn = "CategoryId"
        )
    )
    lateinit var categories: List<Category>

    @Relation(
        parentColumn = "Id",
        entityColumn = "ProjectID",
        associateBy = Junction(
            HistoryBudgetProject::class,
            parentColumn = "HistoryBudgetId",
            entityColumn = "ProjectId"
        )
    )
    lateinit var projects: List<Project?>

    @Relation(
        parentColumn = "Id",
        entityColumn = "ReceiverID",
        associateBy = Junction(
            HistoryBudgetReceiver::class,
            parentColumn = "HistoryBudgetId",
            entityColumn = "ReceiverId"
        )
    )
    lateinit var receivers: List<Receiver?>

    @Relation(
        parentColumn = "Id",
        entityColumn = "Id",
        associateBy = Junction(
            HistoryBudgetTag::class,
            parentColumn = "HistoryBudgetId",
            entityColumn = "TagId"
        )
    )
    lateinit var tags: List<Tag>

}
