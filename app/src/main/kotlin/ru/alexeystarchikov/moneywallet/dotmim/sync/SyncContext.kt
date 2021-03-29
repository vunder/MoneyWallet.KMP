package ru.alexeystarchikov.moneywallet.dotmim.sync

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncStage
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncType
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncWay
import ru.alexeystarchikov.moneywallet.dotmim.sync.parameter.SyncParameters
import java.util.*

class SyncContext(
        @SerializedName("id")
        var sessionId: UUID,

        @SerializedName("sn")
        var scopeName: String,

        @SerializedName("csid")
        var clientScopeId: UUID? = null,

        @SerializedName("typ")
        var syncType: SyncType = SyncType.Normal,

        @SerializedName("way")
        var syncWay: SyncWay = SyncWay.None,

        @SerializedName("stage")
        var syncStage: SyncStage = SyncStage.None,

        @SerializedName("ps")
        var parameters: SyncParameters? = null,

        @SerializedName("ap")
        var additionalProperties: Map<String, String>? = null,

        @SerializedName("pp")
        var progressPercentage: Double = 0.0
) {

    fun copyTo(otherSyncContext: SyncContext) {
        otherSyncContext.parameters = this.parameters;
        otherSyncContext.scopeName = this.scopeName;
        otherSyncContext.sessionId = this.sessionId;
        otherSyncContext.syncStage = this.syncStage;
        otherSyncContext.syncType = this.syncType;
        otherSyncContext.syncWay = this.syncWay;
        otherSyncContext.progressPercentage = this.progressPercentage;

        if (this.additionalProperties != null)
        {
            otherSyncContext.additionalProperties = hashMapOf<String, String>().apply {
                this@SyncContext.additionalProperties!!.forEach { put(it.key, it.value) }
            }
        }
    }
}
