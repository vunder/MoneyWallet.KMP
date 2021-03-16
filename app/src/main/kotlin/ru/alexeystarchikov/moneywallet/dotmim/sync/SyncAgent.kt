package ru.alexeystarchikov.moneywallet.dotmim.sync

import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncProvision
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncType
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.RemoteOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.parameter.SyncParameters
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ServerScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import java.util.*

class SyncAgent(
        clientProvider: CoreProvider,
        private val remoteOrchestrator: RemoteOrchestrator,
        val options: SyncOptions,
        val setup: SyncSetup,
        private val scopeName: String = SyncOptions.DefaultScopeName
) {
    private var localOrchestrator: LocalOrchestrator = LocalOrchestrator(clientProvider, options, setup, scopeName)
    private lateinit var schema: SyncSet
    val parameters: SyncParameters = SyncParameters()

    suspend fun synchronize(syncType: SyncType = SyncType.Normal) {
        val startTime = Calendar.getInstance(Locale.getDefault()).timeInMillis
        var completeTime = startTime

        val context = SyncContext(
                sessionId = UUID.randomUUID(),
                scopeName = this.scopeName,
                parameters = this.parameters,
                syncType = syncType
        )

        try {
            var serverScopeInfo: ServerScopeInfo? = null

            this.localOrchestrator.syncContext = context
            this.remoteOrchestrator.syncContext = context
            this.localOrchestrator.startTime = startTime
            this.remoteOrchestrator.startTime = startTime

            localOrchestrator.beginSession()

            val clientScopeInfo = localOrchestrator.getClientScope()

            context.clientScopeId = clientScopeInfo.id

            if (clientScopeInfo.isNewScope || clientScopeInfo.schema == null) {
                serverScopeInfo = remoteOrchestrator.ensureSchema()
                clientScopeInfo.schema = serverScopeInfo.schema;
                clientScopeInfo.setup = serverScopeInfo.setup;

                // Provision local database
                val provision = EnumSet.of(SyncProvision.Table,SyncProvision.TrackingTable, SyncProvision.StoredProcedures, SyncProvision.Triggers)
                this.localOrchestrator.provision(serverScopeInfo.schema!!, provision, false)

                // Set schema for agent, just to let the opportunity to user to use it.
                this.schema = serverScopeInfo.schema!!
            } else {

            }
        } catch (ex: Throwable) {}

    }

    init {
        remoteOrchestrator.options = options
        remoteOrchestrator.setup = setup
        remoteOrchestrator.scopeName = scopeName
    }
}
