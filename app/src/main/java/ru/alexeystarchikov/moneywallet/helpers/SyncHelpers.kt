package ru.alexeystarchikov.moneywallet.helpers

import com.mimetis.dotmim.sync.SyncOptions
import com.mimetis.dotmim.sync.enumerations.SyncProvision
import com.mimetis.dotmim.sync.orchestrators.LocalOrchestrator
import com.mimetis.dotmim.sync.setup.SetupColumns
import com.mimetis.dotmim.sync.setup.SetupTable
import com.mimetis.dotmim.sync.setup.SyncSetup
import com.mimetis.dotmim.sync.sqlite.SqliteSyncProvider
import ru.alexeystarchikov.moneywallet.dao.migrations.getTablesInfo
import ru.alexeystarchikov.moneywallet.dao.migrations.tableColumns
import java.util.*

fun DatabaseHelper.DbHelper.fillSyncSetup(setup: SyncSetup): SyncSetup =
    this.readableDatabase.let { db ->
        db.getTablesInfo()
            .map { Pair(it.tableName, db.tableColumns(it.tableName)) }
            .filter { pair -> pair.second.any { it.isPk && it.type == "TEXT" } && pair.second.any { it.name == "UserId" } }
            .forEach { pair ->
                setup.tables.add(
                    SetupTable(
                        pair.first,
                        "",
                        SetupColumns().apply {
                            addAll(pair.second.map { it.name })
                        }
                    ))
            }
        return@let setup
    }

fun DatabaseHelper.DbHelper.disableSync() {
    val clientProvider = SqliteSyncProvider(this)
    val syncSetup = this.fillSyncSetup(SyncSetup())
    val orchestrator =
        LocalOrchestrator(clientProvider, SyncOptions(useVerboseErrors = true), syncSetup)
    orchestrator.deleteMetadatas()
    orchestrator.deprovision(
        EnumSet.of(
            SyncProvision.TrackingTable,
            SyncProvision.StoredProcedures,
            SyncProvision.Triggers,
            SyncProvision.ClientScope
        )
    )
    // Do not do VACUUM since it takes too much time
//    this.writableDatabase.execSQL("VACUUM;")
}
