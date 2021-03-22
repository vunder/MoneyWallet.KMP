package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncOptions
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncStage
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.RemoteOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ServerScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.serialization.Converter
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.DotmimService
import java.util.*

class WebClientOrchestrator(
        private val service: DotmimService,
        private val converter: Converter? = null
) : RemoteOrchestrator(FancyCoreProvider(), SyncOptions(), SyncSetup()) {
    override suspend fun ensureSchema(): ServerScopeInfo {
        val ctx = getContext()
        ctx.syncStage = SyncStage.SchemaReading
        if (startTime == null)
            startTime = Calendar.getInstance(Locale.getDefault()).timeInMillis

        val httpMessage = HttpMessageEnsureScopesRequest(ctx)
        val ensureScopesResponse = service.ensureScope(httpMessage, converter)

        ensureScopesResponse.serverScopeInfo.schema = ensureScopesResponse.schema
        this.setup = ensureScopesResponse.serverScopeInfo.setup
        setContext(ensureScopesResponse.syncContext)

        return ensureScopesResponse.serverScopeInfo
    }

    /**
     * Get server scope from server, by sending an http request to the server
     */
    override suspend fun getServerScope(): ServerScopeInfo {
        val ctx = getContext()
        ctx.syncStage = SyncStage.ScopeLoading

        if (this.startTime == null)
            this.startTime = Calendar.getInstance(Locale.getDefault()).timeInMillis

        val args = HttpMessageEnsureScopesRequest(ctx)
        val ensureScopesResponse = service.ensureScope(args, this.converter)

        // Affect local setup
        this.setup = ensureScopesResponse.serverScopeInfo.setup
        // Reaffect context
        this.setContext(ensureScopesResponse.syncContext)

        // Return scopes and new shema
        return ensureScopesResponse.serverScopeInfo
    }

    private fun setContext(context: SyncContext) {
        val ctx = getContext()
        context.copyTo(ctx)
    }
}
