package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.BudgetEditHistory
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import kotlin.uuid.Uuid

/**
 * Added tables to store history of changes in Budget (HistoryBudget*)
 */
object Migration29 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(28, 29) {
        override fun doMigrate(connection: SQLiteConnection) {
            connection.execSQL("CREATE TABLE IF NOT EXISTS `HistoryBudget` (`Id` TEXT NOT NULL, `EditMode` TEXT NOT NULL, `EditDate` TEXT, `BudgetId` TEXT NOT NULL, `Name` TEXT NOT NULL, `Type` INTEGER NOT NULL, `AmountLimit` REAL NOT NULL, `StartDate` INTEGER, `EndDate` INTEGER, `UserId` TEXT, PRIMARY KEY(`Id`))")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `HistoryBudgetBudgetIdIndex` ON `HistoryBudget` (`BudgetId`)")

            connection.execSQL("CREATE TABLE IF NOT EXISTS `HistoryBudgetAccount` (`Id` TEXT NOT NULL, `HistoryBudgetId` TEXT NOT NULL, `AccountId` TEXT NOT NULL, `UserId` TEXT, PRIMARY KEY(`Id`))")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `HistoryBudgetAccountAccountIndex` ON `HistoryBudgetAccount` (`AccountId`)")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `HistoryBudgetAccountHistoryBudgetIndex` ON `HistoryBudgetAccount` (`HistoryBudgetId`)")

            connection.execSQL("CREATE TABLE IF NOT EXISTS `HistoryBudgetCategory` (`Id` TEXT NOT NULL, `HistoryBudgetId` TEXT NOT NULL, `CategoryId` TEXT NOT NULL, `UserId` TEXT, PRIMARY KEY(`Id`))")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `HistoryBudgetCategoryHistoryBudgetIndex` ON `HistoryBudgetCategory` (`HistoryBudgetId`)")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `HistoryBudgetCategoryCategoryIndex` ON `HistoryBudgetCategory` (`CategoryId`)")

            connection.execSQL("CREATE TABLE IF NOT EXISTS `HistoryBudgetProject` (`Id` TEXT NOT NULL, `HistoryBudgetId` TEXT NOT NULL, `ProjectId` TEXT, `UserId` TEXT, PRIMARY KEY(`Id`))")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `HistoryBudgetProjectHistoryBudgetIndex` ON `HistoryBudgetProject` (`HistoryBudgetId`)")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `HistoryBudgetProjectProjectIndex` ON `HistoryBudgetProject` (`ProjectId`)")

            connection.execSQL("CREATE TABLE IF NOT EXISTS `HistoryBudgetReceiver` (`Id` TEXT NOT NULL, `HistoryBudgetId` TEXT NOT NULL, `ReceiverId` TEXT, `UserId` TEXT, PRIMARY KEY(`Id`))")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `HistoryBudgetReceiverHistoryBudgetIndex` ON `HistoryBudgetReceiver` (`HistoryBudgetId`)")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `HistoryBudgetReceiverReceiverIndex` ON `HistoryBudgetReceiver` (`ReceiverId`)")

            connection.execSQL("CREATE TABLE IF NOT EXISTS `HistoryBudgetTag` (`Id` TEXT NOT NULL, `HistoryBudgetId` TEXT NOT NULL, `TagId` TEXT NOT NULL, `UserId` TEXT, PRIMARY KEY(`Id`))")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `HistoryBudgetTagHistoryBudgetIndex` ON `HistoryBudgetTag` (`HistoryBudgetId`)")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `HistoryBudgetTagTagIndex` ON `HistoryBudgetTag` (`TagId`)")

            connection.prepare("SELECT BudgetID, Name, Type, AmountLimit, StartDate, EndDate FROM Budget")
                .use { cursor ->
                    while (cursor.step()) {
                        val budgetId = cursor.getText(0)
                        val budgetName = cursor.getText(1)
                        val budgetType = cursor.getInt(2)
                        val budgetLimit = cursor.getDouble(3)
                        val budgetStart = if (cursor.isNull(4)) null else cursor.getInt(4)
                        val budgetEnd = if (cursor.isNull(5)) null else cursor.getInt(5)
                        val historyId = Uuid.new().asString()
                        connection.execSQL(
                            "INSERT INTO HistoryBudget (Id, EditMode, EditDate, BudgetId, Name, Type, AmountLimit, StartDate, EndDate) VALUES ('$historyId', '${BudgetEditHistory.Create}', '${
                                DateTypeConverter.toString(
                                    currentLocalDateTime()
                                )
                            }', '$budgetId', '$budgetName', $budgetType, $budgetLimit, $budgetStart, $budgetEnd)"
                        )
                        connection.prepare("SELECT AccountAccountID FROM BudgetAccount WHERE ParentBudgetBudgetID='$budgetId'")
                            .use { accountCursor ->
                                while (accountCursor.step()) {
                                    val accountId = accountCursor.getText(0)
                                    connection.execSQL(
                                        "INSERT INTO HistoryBudgetAccount (Id, HistoryBudgetId, AccountId) VALUES ('${
                                            Uuid.new().asString()
                                        }', '$historyId', '$accountId')"
                                    )
                                }
                            }
                        connection.prepare("SELECT CategoryCategoryID FROM BudgetCategory WHERE ParentBudgetBudgetID='$budgetId'")
                            .use { categoryCursor ->
                                while (categoryCursor.step()) {
                                    val categoryId = categoryCursor.getText(0)
                                    connection.execSQL(
                                        "INSERT INTO HistoryBudgetCategory (Id, HistoryBudgetId, CategoryId) VALUES ('${
                                            Uuid.new().asString()
                                        }', '$historyId', '$categoryId')"
                                    )
                                }
                            }
                        connection.prepare("SELECT ProjectProjectID FROM BudgetProject WHERE ParentBudgetBudgetID='$budgetId'")
                            .use { projectCursor ->
                                while (projectCursor.step()) {
                                    if (projectCursor.isNull(0)) {
                                        connection.execSQL(
                                            "INSERT INTO HistoryBudgetProject (Id, HistoryBudgetId, ProjectId) VALUES ('${
                                                Uuid.new().asString()
                                            }', '$historyId', NULL)"
                                        )
                                    } else {
                                        val projectId = projectCursor.getText(0)
                                        connection.execSQL(
                                            "INSERT INTO HistoryBudgetProject (Id, HistoryBudgetId, ProjectId) VALUES ('${
                                                Uuid.new().asString()
                                            }', '$historyId', '$projectId')"
                                        )
                                    }
                                }
                            }
                        connection.prepare("SELECT ReceiverReceiverID FROM BudgetReceiver WHERE ParentBudgetBudgetID='$budgetId'")
                            .use { receiverCursor ->
                                while (receiverCursor.step()) {
                                    if (receiverCursor.isNull(0)) {
                                        connection.execSQL(
                                            "INSERT INTO HistoryBudgetReceiver (Id, HistoryBudgetId, ReceiverId) VALUES ('${
                                                Uuid.new().asString()
                                            }', '$historyId', NULL)"
                                        )
                                    } else {
                                        val receiverId = receiverCursor.getText(0)
                                        connection.execSQL(
                                            "INSERT INTO HistoryBudgetReceiver (Id, HistoryBudgetId, ReceiverId) VALUES ('${
                                                Uuid.new().asString()
                                            }', '$historyId', '$receiverId')"
                                        )
                                    }
                                }
                            }
                        connection.prepare("SELECT TagId FROM BudgetTag WHERE ParentBudgetId='$budgetId'")
                            .use { tagCursor ->
                                while (tagCursor.step()) {
                                    val tagId = tagCursor.getText(0)
                                    connection.execSQL(
                                        "INSERT INTO HistoryBudgetTag (Id, HistoryBudgetId, TagId) VALUES ('${
                                            Uuid.new().asString()
                                        }', '$historyId', '$tagId')"
                                    )
                                }
                            }
                    }
                }
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 17, 29)
        }
    }
}
