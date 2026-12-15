package ru.alexeystarchikov.moneywallet.preferences.database.domain

import kotlinx.io.IOException
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper.Error
import kotlin.test.Test
import kotlin.test.assertEquals

class RestoreFailureClassifierTest {
    @Test
    fun malformedDatabaseIsCorrupted() = assertEquals(
        Error.Corrupted,
        RestoreFailureClassifier.classify(RuntimeException("database disk image is malformed (code 11 SQLITE_CORRUPT)"))
    )

    @Test
    fun notADatabaseIsCorrupted() = assertEquals(
        Error.Corrupted,
        RestoreFailureClassifier.classify(RuntimeException("file is not a database (code 26)"))
    )

    @Test
    fun permissionDeniedIsNoAccess() = assertEquals(
        Error.NoAccess,
        RestoreFailureClassifier.classify(IOException("open failed: EACCES (Permission denied)"))
    )

    @Test
    fun noSpaceIsInsufficientStorage() = assertEquals(
        Error.InsufficientStorage,
        RestoreFailureClassifier.classify(IOException("write failed: ENOSPC (No space left on device)"))
    )

    @Test
    fun diskFullIsInsufficientStorage() = assertEquals(
        Error.InsufficientStorage,
        RestoreFailureClassifier.classify(RuntimeException("database or disk is full (code 13 SQLITE_FULL)"))
    )

    @Test
    fun causeChainIsInspected() = assertEquals(
        Error.NoAccess,
        RestoreFailureClassifier.classify(RuntimeException("wrapper", IOException("Permission denied")))
    )

    @Test
    fun unknownFallsBackToGivenError() = assertEquals(
        Error.DatabaseQuery,
        RestoreFailureClassifier.classify(RuntimeException("boom"), Error.DatabaseQuery)
    )

    @Test
    fun unknownDefaultsToException() = assertEquals(
        Error.Exception,
        RestoreFailureClassifier.classify(RuntimeException("boom"))
    )
}
