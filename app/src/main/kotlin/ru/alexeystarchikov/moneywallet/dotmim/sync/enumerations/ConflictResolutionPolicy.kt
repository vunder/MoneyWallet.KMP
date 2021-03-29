package ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations

/**
 * Represents the options for the conflict resolution policy to use for synchronization.
 * Used in the configuration class
 */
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
