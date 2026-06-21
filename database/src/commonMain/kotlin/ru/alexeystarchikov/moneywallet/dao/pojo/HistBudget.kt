package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room3.Embedded
import androidx.room3.Junction
import androidx.room3.Relation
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
        parentColumns = ["Id"],
        entityColumns = ["AccountID"],
        associateBy = Junction(
            HistoryBudgetAccount::class,
            parentColumns = ["HistoryBudgetId"],
            entityColumns = ["AccountId"]
        )
    )
    lateinit var accounts: List<Account>

    @Relation(
        parentColumns = ["Id"],
        entityColumns = ["CategoryID"],
        associateBy = Junction(
            HistoryBudgetCategory::class,
            parentColumns = ["HistoryBudgetId"],
            entityColumns = ["CategoryId"]
        )
    )
    lateinit var categories: List<Category>

    @Relation(
        parentColumns = ["Id"],
        entityColumns = ["ProjectID"],
        associateBy = Junction(
            HistoryBudgetProject::class,
            parentColumns = ["HistoryBudgetId"],
            entityColumns = ["ProjectId"]
        )
    )
    lateinit var projects: List<Project?>

    @Relation(
        parentColumns = ["Id"],
        entityColumns = ["ReceiverID"],
        associateBy = Junction(
            HistoryBudgetReceiver::class,
            parentColumns = ["HistoryBudgetId"],
            entityColumns = ["ReceiverId"]
        )
    )
    lateinit var receivers: List<Receiver?>

    @Relation(
        parentColumns = ["Id"],
        entityColumns = ["Id"],
        associateBy = Junction(
            HistoryBudgetTag::class,
            parentColumns = ["HistoryBudgetId"],
            entityColumns = ["TagId"]
        )
    )
    lateinit var tags: List<Tag>

}
