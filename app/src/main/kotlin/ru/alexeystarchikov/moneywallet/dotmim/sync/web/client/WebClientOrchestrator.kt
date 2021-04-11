package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import ru.alexeystarchikov.moneywallet.dotmim.sync.*
import ru.alexeystarchikov.moneywallet.dotmim.sync.args.*
import ru.alexeystarchikov.moneywallet.dotmim.sync.batch.BatchInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.ConflictResolutionPolicy
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncStage
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesApplied
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesSelected
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.RemoteOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ServerScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.serialization.Converter
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.ContainerSet
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.DotmimService
import java.net.URL
import java.util.*

class WebClientOrchestrator(
        private val service: DotmimService,
        private val authHeader: String,
        private val converter: Converter? = null,
        private val maxDownladingDegreeOfParallelism: Int = 4
) : RemoteOrchestrator(FancyCoreProvider(), SyncOptions(), SyncSetup()) {
    /**
     * Send a request to remote web proxy for First step : Ensure scopes and schema
     */
    override suspend fun ensureSchema(progress: Progress<ProgressArgs>?): ServerScopeInfo {
        val ctx = getContext()
        ctx.syncStage = SyncStage.SchemaReading
        if (startTime == null)
            startTime = Calendar.getInstance(Locale.getDefault()).timeInMillis

        // Raise progress for sending request and waiting server response
        val sendingRequestArgs = HttpGettingSchemaRequestArgs(ctx, this.getServiceHost())
//        await this.InterceptAsync(sendingRequestArgs, cancellationToken).ConfigureAwait(false)
        this.reportProgress(ctx, progress, sendingRequestArgs)

        val httpMessage = HttpMessageEnsureScopesRequest(ctx)
        val ensureScopesResponse = service.ensureSchema(authHeader, httpMessage, converter)

        if (ensureScopesResponse.serverScopeInfo == null || ensureScopesResponse.schema == null || ensureScopesResponse.schema.tables.size <= 0)
            throw Exception("ArgumentException: Schema from EnsureScope can't be null and may contains at least one table")

        ensureScopesResponse.schema.ensureSchema()
        ensureScopesResponse.serverScopeInfo.schema = ensureScopesResponse.schema

        // Affect local setup
        this.setup = ensureScopesResponse.serverScopeInfo.setup

        // Reaffect context
        setContext(ensureScopesResponse.syncContext)

        // Report progress
//        var args = new HttpGettingSchemaResponseArgs(ensureScopesResponse.ServerScopeInfo, ensureScopesResponse.Schema, ensureScopesResponse.SyncContext, this.GetServiceHost());
//        await this.InterceptAsync(args, cancellationToken).ConfigureAwait(false);

        // Return scopes and new shema
        return ensureScopesResponse.serverScopeInfo
    }

    /**
     * Get server scope from server, by sending an http request to the server
     */
    override suspend fun getServerScope(progress: Progress<ProgressArgs>?): ServerScopeInfo {
        val ctx = getContext()
        ctx.syncStage = SyncStage.ScopeLoading

        if (this.startTime == null)
            this.startTime = Calendar.getInstance(Locale.getDefault()).timeInMillis

        // Raise progress for sending request and waiting server response
        val sendingRequestArgs = HttpGettingScopeRequestArgs(ctx, this.getServiceHost())
//        await this.InterceptAsync(sendingRequestArgs, cancellationToken).ConfigureAwait(false)
        this.reportProgress(ctx, progress, sendingRequestArgs)

        val args = HttpMessageEnsureScopesRequest(ctx)
        val ensureScopesResponse = service.ensureScope(authHeader, args, this.converter)

        // Affect local setup
        this.setup = ensureScopesResponse.serverScopeInfo.setup
        // Reaffect context
        this.setContext(ensureScopesResponse.syncContext)

        // Return scopes and new shema
        return ensureScopesResponse.serverScopeInfo
    }

    override suspend fun getSnapshot(schema: SyncSet?, progress: Progress<ProgressArgs>?): Triple<Long, BatchInfo?, DatabaseChangesSelected> {
        var ctx = getContext()
        var schemaVar = schema

        if (this.startTime == null)
            this.startTime = Calendar.getInstance(Locale.getDefault()).timeInMillis

        // Make a remote call to get Schema from remote provider
        if (schemaVar == null) {
            val serverScopeInfo = this.ensureSchema(progress)
            schemaVar = serverScopeInfo.schema
            schemaVar?.ensureSchema()
        }

        ctx.syncStage = SyncStage.SnapshotApplying

        // Create the BatchInfo and SyncContext to return at the end
        // Set InMemory by default to "true", but the real value is coming from server side
        val serverBatchInfo = BatchInfo(false, schemaVar!!, this.options.batchDirectory)

        var isLastBatch: Boolean
        //timestamp generated by the server, hold in the client db
        var remoteClientTimestamp: Long

        // generate a message to send
        val changesToSend = HttpMessageSendChangesRequest(ctx, null, 0, 0, true, null)

        // Raise progress for sending request and waiting server response
        val requestArgs = HttpGettingServerChangesRequestArgs(0, 0, ctx, this.getServiceHost())
//        await this.InterceptAsync(requestArgs, cancellationToken).ConfigureAwait(false)
        this.reportProgress(ctx, progress, requestArgs)

        var httpMessageContent = service.sendChanges(authHeader, changesToSend, this.converter)

        // if no snapshot available, return empty response
        if (httpMessageContent.changes == null)
            return Pair(httpMessageContent.remoteClientTimestamp, null)

        serverBatchInfo.rowsCount = httpMessageContent.serverChangesSelected?.totalChangesSelected
                ?: 0

        // While we are not reaching the last batch from server
        do {
            // Check if we are at the last batch.
            // If so, we won't make another loop
            isLastBatch = httpMessageContent.isLastBatch
            ctx = httpMessageContent.syncContext
            remoteClientTimestamp = httpMessageContent.remoteClientTimestamp

            val changesSet = SyncSet()

            for (tbl in httpMessageContent.changes!!.tables)
                DbSyncAdapter.createChangesTable(serverBatchInfo.sanitizedSchema.tables[tbl.tableName, tbl.schemaName]!!, changesSet)

            changesSet.importContainerSet(httpMessageContent.changes!!, false)

            if (this.converter != null && changesSet.hasRows)
                afterDeserializedRows(changesSet)

            // Create a BatchPartInfo instance
            serverBatchInfo.addChanges(changesSet, httpMessageContent.batchIndex, isLastBatch, this)

            // Free some memory
            if (httpMessageContent.changes != null) {
                httpMessageContent.changes?.clear()
                httpMessageContent.changes = null
            }

            changesSet.clear()

            if (!isLastBatch) {
                // Ask for the next batch index
                val requestBatchIndex = httpMessageContent.batchIndex + 1

                // Create the message enveloppe
                val httpMessage = HttpMessageGetMoreChangesRequest(ctx, requestBatchIndex)

                httpMessageContent = service.moreChanges(authHeader, httpMessage, this.converter)
            }

        } while (!isLastBatch)

        // Reaffect context
        this.setContext(httpMessageContent.syncContext)

        return Pair(remoteClientTimestamp, serverBatchInfo)
    }

    override suspend fun applyThenGetChanges(scope: ScopeInfo, clientBatchInfo: BatchInfo?,
                                             progress: Progress<ProgressArgs>?
    ): Tuple<Long, BatchInfo, ConflictResolutionPolicy, DatabaseChangesApplied?, DatabaseChangesSelected?> {
        // Get context or create a new one
        var ctx = this.getContext()

        if (this.startTime == null)
            this.startTime = Calendar.getInstance(Locale.getDefault()).timeInMillis

        // is it something that could happens ?
        val schema = if (scope.schema == null) {
            // Make a remote call to get Schema from remote provider
            val serverScopeInfo = this.ensureSchema(progress)
            serverScopeInfo.schema
        } else {
            scope.schema
        }

        schema?.ensureSchema()

        ctx.syncStage = SyncStage.ChangesApplying

        // if we don't have any BatchPartsInfo, just generate a new one to get, at least, something to send to the server
        // and get a response with new data from server

        var clientBatchInfoVar = clientBatchInfo
        if (clientBatchInfoVar == null)
            clientBatchInfoVar = BatchInfo(true, schema!!)

        // Get sanitized schema, without readonly columns
        val sanitizedSchema = clientBatchInfoVar.sanitizedSchema

        // --------------------------------------------------------------
        // STEP 1 : Send everything to the server side
        // --------------------------------------------------------------

        // response
        var httpMessageContent = HttpMessageSendChangesResponse(
                HttpStep.SendChanges, ctx, 0, 0, false,
                0, null, null,
                null, ConflictResolutionPolicy.ClientWins
        )


        // If not in memory and BatchPartsInfo.Count == 0, nothing to send.
        // But we need to send something, so generate a little batch part
        if (clientBatchInfoVar.inMemory || (!clientBatchInfoVar.inMemory && clientBatchInfoVar.batchPartsInfo!!.isEmpty())) {
            val changesToSend = HttpMessageSendChangesRequest(ctx, scope)

            if (this.converter != null && clientBatchInfoVar.inMemoryData != null && clientBatchInfoVar.inMemoryData!!.hasRows)
                this.beforeSerializeRows(clientBatchInfoVar.inMemoryData!!)

            val containerSet = if (clientBatchInfoVar.inMemoryData == null) ContainerSet() else clientBatchInfoVar.inMemoryData!!.getContainerSet()
            changesToSend.changes = containerSet
            changesToSend.isLastBatch = true
            changesToSend.batchIndex = 0
            changesToSend.batchCount = when {
                clientBatchInfoVar.inMemoryData == null -> 0
                clientBatchInfoVar.batchPartsInfo == null -> 0
                else -> clientBatchInfoVar.batchPartsInfo!!.size
            }
            val inMemoryRowsCount = changesToSend.changes!!.rowsCount()

            ctx.progressPercentage += 0.125

            val args2 = HttpSendingClientChangesRequestArgs(changesToSend, inMemoryRowsCount, inMemoryRowsCount, this.getServiceHost())
//            await this.InterceptAsync(args2, cancellationToken).ConfigureAwait(false);
            this.reportProgress(ctx, progress, args2)

            httpMessageContent = service.sendChanges(authHeader, changesToSend, this.converter)

        } else {
            var tmpRowsSendedCount = 0

            // Foreach part, will have to send them to the remote
            // once finished, return context
            val initialPctProgress1 = ctx.progressPercentage
            for (bpi in clientBatchInfoVar.batchPartsInfo!!.sortedBy { bpi -> bpi.index }) {
                // If BPI is InMempory, no need to deserialize from disk
                // othewise load it
                bpi.loadBatch(sanitizedSchema, clientBatchInfoVar.getDirectoryFullPath(), this)

                val changesToSend = HttpMessageSendChangesRequest(ctx, scope)

                if (this.converter != null && bpi.data!!.hasRows)
                    beforeSerializeRows(bpi.data!!)

                // Set the change request properties
                changesToSend.changes = bpi.data!!.getContainerSet()
                changesToSend.isLastBatch = bpi.isLastBatch
                changesToSend.batchIndex = bpi.index
                changesToSend.batchCount = clientBatchInfoVar.batchPartsInfo!!.size

                tmpRowsSendedCount += changesToSend.changes!!.rowsCount()

                ctx.progressPercentage = initialPctProgress1 + ((changesToSend.batchIndex + 1) * 0.2 / changesToSend.batchCount)
                val args2 = HttpSendingClientChangesRequestArgs(changesToSend, tmpRowsSendedCount, clientBatchInfoVar.rowsCount, this.getServiceHost())
//                await this.InterceptAsync(args2, cancellationToken).ConfigureAwait(false)
                this.reportProgress(ctx, progress, args2)

                // serialize message
//                var serializer = this.SerializerFactory.GetSerializer<HttpMessageSendChangesRequest>();
//                var binaryData = await serializer . SerializeAsync (changesToSend);


                httpMessageContent = service.sendChanges(authHeader, changesToSend, this.converter)

                // for some reasons, if server don't want to wait for more, just break
                // That should never happened, actually
                if (httpMessageContent.serverStep != HttpStep.SendChangesInProgress)
                    break

            }

        }

        // --------------------------------------------------------------
        // STEP 2 : Receive everything from the server side
        // --------------------------------------------------------------

        // Now we have sent all the datas to the server and now :
        // We have a FIRST response from the server with new datas
        // 1) Could be the only one response (enough or InMemory is set on the server side)
        // 2) Could bt the first response and we need to download all batchs

        ctx.syncStage = SyncStage.ChangesSelecting
        val initialPctProgress = 0.55
        ctx.progressPercentage = initialPctProgress


        // Get if we need to work in memory or serialize things
        val workInMemoryLocally = this.options.batchSize == 0

        // Create the BatchInfo
        val serverBatchInfo = BatchInfo(workInMemoryLocally, schema!!, this.options.batchDirectory)

        // Set correct rows count
        serverBatchInfo.rowsCount = httpMessageContent.serverChangesSelected?.totalChangesSelected
                ?: 0
        // stats
        var serverChangesSelected: DatabaseChangesSelected?
        var clientChangesApplied: DatabaseChangesApplied?

        //timestamp generated by the server, hold in the client db
        var remoteClientTimestamp: Long

        // Raise response from server containing some changes (all if only 1 batch)
//        val args = HttpGettingServerChangesResponseArgs (httpMessageContent, this.getServiceHost())
//        await this.InterceptAsync(args, cancellationToken).ConfigureAwait(false)

        // While we are not reaching the last batch from server
        do {

            // Check if we are at the last batch.
            // If so, we won't make another loop
            isLastBatch = httpMessageContent.isLastBatch
            serverChangesSelected = httpMessageContent.serverChangesSelected
            clientChangesApplied = httpMessageContent.clientChangesApplied
            ctx = httpMessageContent.syncContext
            remoteClientTimestamp = httpMessageContent.remoteClientTimestamp

            val changesSet = SyncSet()

            for (tbl in httpMessageContent.changes!!.tables)
                DbSyncAdapter.createChangesTable(clientBatchInfoVar.sanitizedSchema.tables[tbl.tableName, tbl.schemaName]!!, changesSet)

            changesSet.importContainerSet(httpMessageContent.changes!!, false)

            if (this.converter != null && changesSet.hasRows)
                afterDeserializedRows(changesSet)

            // Create a BatchPartInfo instance
            serverBatchInfo.addChanges(changesSet, httpMessageContent.batchIndex, isLastBatch, this)

            // free some memory
            if (!workInMemoryLocally && httpMessageContent.changes != null)
                httpMessageContent.changes?.clear()

            if (!workInMemoryLocally)
                changesSet.clear()

            if (!isLastBatch) {
                // Next batch index
                val requestBatchIndex = httpMessageContent.batchIndex + 1

                // Create the message enveloppe
                val httpMessage = HttpMessageGetMoreChangesRequest(ctx, requestBatchIndex)

                // Raise get changes request
                ctx.progressPercentage = initialPctProgress + ((httpMessageContent.batchIndex + 1) * 0.2 / httpMessageContent.batchCount!!)

                val args2 = HttpGettingServerChangesRequestArgs(bpi requestBatchIndex, httpMessageContent.batchIndex, httpMessageContent.batchCount!!, httpMessageContent.syncContext, this.getServiceHost())
//                await this.InterceptAsync(args2, cancellationToken).ConfigureAwait(false)
                this.reportProgress(ctx, progress, args2)

                httpMessageContent = service.moreChanges(authHeader, httpMessage, this.converter)

                // Raise response from server containing a batch changes
//                val args3 = HttpGettingServerChangesResponseArgs (httpMessageContent, this.GetServiceHost())
//                await this.InterceptAsync(args3, cancellationToken).ConfigureAwait(false)
            }

        } while (!isLastBatch)

        // generate the new scope item
        this.completeTime = Calendar.getInstance(Locale.getDefault()).timeInMillis

        // Reaffect context
        this.setContext(httpMessageContent.syncContext)

        return Tuple(remoteClientTimestamp, serverBatchInfo,
                httpMessageContent.conflictResolutionPolicy, clientChangesApplied, serverChangesSelected)
    }

    private fun setContext(context: SyncContext) {
        val ctx = getContext()
        context.copyTo(ctx)
    }

    private fun afterDeserializedRows(data: SyncSet) =
            data.tables
                    .filter { table -> table.rows.isNotEmpty() }
                    .forEach { table -> table.rows.forEach { row -> this.converter?.afterDeserialized(row) } }

    private fun getServiceHost() =
            URL(service.serviceAddress).host

    private fun beforeSerializeRows(data: SyncSet) {
        data.tables
                .filter { table -> table.rows.isNotEmpty() }
                .forEach { table ->
                    table.rows.forEach { row -> this.converter?.beforeSerialize(row) }
                }
    }
}
