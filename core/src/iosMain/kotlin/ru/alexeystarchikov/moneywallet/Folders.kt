package ru.alexeystarchikov.moneywallet

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationDirectory
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
fun documentDirectory(): String {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(documentDirectory?.path)
}

@OptIn(ExperimentalForeignApi::class)
fun cacheDirectory(): String {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSCachesDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(documentDirectory?.path)
}

@OptIn(ExperimentalForeignApi::class)
fun applicationDirectory(): String {
//    return requireNotNull(NSBundle.mainBundle.resourceURL?.path)
    val dirPaths =
        NSSearchPathForDirectoriesInDomains(NSApplicationDirectory, NSUserDomainMask, true)
    Log.d("", "applicationDirectory=${dirPaths[0].toString()}")
    return dirPaths[0].toString()
//    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
//        directory = NSApplicationDirectory,
//        inDomain = NSUserDomainMask,
//        appropriateForURL = null,
//        create = false,
//        error = null,
//    )
//    return requireNotNull(documentDirectory?.path)
}