package ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations

enum class SyncDirection(val value: Int) {
    /// <summary>
    /// Table will be sync from server to client and from client to server
    /// </summary>
    Bidirectional(0),

    /// <summary>
    /// Table will be sync from server to client only.
    /// All changes occured client won't be uploaded to server
    /// </summary>
    DownloadOnly(2),

    /// <summary>
    /// Table will be sync from client to server only
    /// All changes from server won't be downloaded to client
    /// </summary>
    UploadOnly(4)
}
