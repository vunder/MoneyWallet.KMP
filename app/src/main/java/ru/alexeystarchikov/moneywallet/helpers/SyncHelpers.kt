package ru.alexeystarchikov.moneywallet.helpers

import com.mimetis.dotmim.sync.SyncAgent
import com.mimetis.dotmim.sync.SyncOptions
import com.mimetis.dotmim.sync.enumerations.SyncProvision
import com.mimetis.dotmim.sync.setup.SetupColumns
import com.mimetis.dotmim.sync.setup.SetupTable
import com.mimetis.dotmim.sync.setup.SyncSetup
import com.mimetis.dotmim.sync.sqlite.SqliteSyncProvider
import com.mimetis.dotmim.sync.web.client.WebClientOrchestrator
import ru.alexeystarchikov.moneywallet.dao.migrations.getTablesInfo
import ru.alexeystarchikov.moneywallet.dao.migrations.tableColumns
import java.util.*

fun DatabaseHelper.DbHelper.fillSyncSetup(setup: SyncSetup): SyncSetup =
    this.readableDatabase.use { db ->
        db.getTablesInfo()
            .filter { tableInfo ->
                val columns = db.tableColumns(tableInfo.tableName)
                columns.any { it.isPk && it.type == "TEXT" }
            }
            .map { tableInfo -> tableInfo.tableName }
            .forEach { tableName ->
                setup.tables.add(SetupTable(
                    tableName,
                    "",
                    SetupColumns().apply {
                        addAll(db.tableColumns(tableName).map { it.name })
                    }
                ))
            }
        return@use setup
    }

fun DatabaseHelper.DbHelper.disableSync() {
    val clientProvider = SqliteSyncProvider(this)
    val syncSetup = this.fillSyncSetup(SyncSetup())
    val agent = SyncAgent(
        clientProvider,
        WebClientOrchestrator(""),
        SyncOptions(useVerboseErrors = true),
        syncSetup
    )
    agent.localOrchestrator.deleteMetadatas()
    agent.localOrchestrator.deprovision(
        EnumSet.of(
            SyncProvision.TrackingTable,
            SyncProvision.StoredProcedures,
            SyncProvision.Triggers,
            SyncProvision.ClientScope
        )
    )
}
