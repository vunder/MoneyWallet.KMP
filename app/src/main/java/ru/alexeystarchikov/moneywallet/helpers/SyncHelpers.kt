package ru.alexeystarchikov.moneywallet.helpers

import com.mimetis.dotmim.sync.setup.SetupColumns
import com.mimetis.dotmim.sync.setup.SetupTable
import com.mimetis.dotmim.sync.setup.SyncSetup
import ru.alexeystarchikov.moneywallet.dao.migrations.getTablesInfo
import ru.alexeystarchikov.moneywallet.dao.migrations.tableColumns

fun SyncSetup.fillSyncSetup(helper: DatabaseHelper.DbHelper) =
    helper.readableDatabase.use { db ->
        db.getTablesInfo()
            .filter { tableInfo ->
                val columns = db.tableColumns(tableInfo.tableName)
                columns.any { it.isPk && it.type == "TEXT" }
            }
            .map { tableInfo -> tableInfo.tableName }
            .forEach { tableName ->
                this.tables.add(SetupTable(
                    tableName,
                    "",
                    SetupColumns().apply {
                        addAll(db.tableColumns(tableName).map { it.name })
                    }
                ))
            }
    }
