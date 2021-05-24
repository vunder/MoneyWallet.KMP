package ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.synchronization.data.EnumByNameSerializer

class ConflictResolutionPolicySerializer : EnumByNameSerializer<ConflictResolutionPolicy>()

/**
 * Represents the options for the conflict resolution policy to use for synchronization.
 * Used in the configuration class
 */
@Serializable(with = ConflictResolutionPolicySerializer::class)
enum class ConflictResolutionPolicy {
    /**
     * Indicates that the change on the server wins in case of a conflict.
     */
    ServerWins,

    /**
     * Indicates that the change sent by the client wins in case of a conflict.
     */
    ClientWins
}
