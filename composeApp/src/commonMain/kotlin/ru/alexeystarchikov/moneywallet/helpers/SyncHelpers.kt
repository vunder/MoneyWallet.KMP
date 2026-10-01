package ru.alexeystarchikov.moneywallet.helpers

import androidx.sqlite.SQLiteConnection
import com.mimetis.dotmim.sync.SyncOptions
import com.mimetis.dotmim.sync.enumerations.SyncProvision
import com.mimetis.dotmim.sync.orchestrators.LocalOrchestrator
import com.mimetis.dotmim.sync.setup.SetupColumns
import com.mimetis.dotmim.sync.setup.SetupTable
import com.mimetis.dotmim.sync.setup.SyncSetup
import com.mimetis.dotmim.sync.sqlite.SqliteSyncProvider
import ru.alexeystarchikov.moneywallet.dao.migrations.getTablesInfo
import ru.alexeystarchikov.moneywallet.dao.migrations.tableColumns

fun SQLiteConnection.fillSyncSetup(setup: SyncSetup = SyncSetup()): SyncSetup {
    this.getTablesInfo()
        .filter { !it.sql.contains("fts5(") }
        .map { it.tableName to this.tableColumns(it.tableName) }
        .filter { pair -> pair.second.any { it.isPK && it.type == "BLOB" } && pair.second.any { it.name == "UserId" } }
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
    return setup
}

fun SQLiteConnection.disableSync() {
    try {
        val clientProvider = SqliteSyncProvider(this)
        val syncSetup = this.fillSyncSetup(SyncSetup())
        val orchestrator =
            LocalOrchestrator(clientProvider, SyncOptions(useVerboseErrors = true), syncSetup)
        orchestrator.deleteMetadatas()
        orchestrator.deprovision(
            hashSetOf(
                SyncProvision.TrackingTable,
                SyncProvision.StoredProcedures,
                SyncProvision.Triggers,
                SyncProvision.ClientScope
            )
        )
        // Do not do VACUUM since it takes too much time
//    this.writableDatabase.execSQL("VACUUM;")
    } catch (_: Throwable) {
    }
}
