package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

enum class HttpStep {
    None,
    EnsureSchema,
    EnsureScopes,
    SendChanges,
    SendChangesInProgress,
    GetChanges,
    GetEstimatedChangesCount,
    GetMoreChanges,
    GetChangesInProgress,
    GetSnapshot,
    GetSummary,
    SendEndDownloadChanges
}
