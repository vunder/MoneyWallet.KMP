package ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations

/**
 * Sync direction : Can be Bidirectional (default), DownloadOnly, UploadOnly
 */
enum class SyncDirection(val value: Int) {
    /**
     * Table will be sync from server to client and from client to server
     */
    Bidirectional(0),

    /**
     * Table will be sync from server to client only.
     * All changes occured client won't be uploaded to server
     */
    DownloadOnly(2),

    /**
     * Table will be sync from client to server only
     * All changes from server won't be downloaded to client
     */
    UploadOnly(4)
}
