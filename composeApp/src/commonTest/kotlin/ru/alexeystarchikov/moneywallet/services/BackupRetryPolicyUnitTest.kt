package ru.alexeystarchikov.moneywallet.services

import kotlin.test.Test
import kotlin.test.assertEquals

class BackupRetryPolicyUnitTest {
    private val period = 7

    @Test
    fun successSchedulesNextRegularBackupAndResetsFailures() {
        assertEquals(NextBackupRun(7 * 24 * 60, 0, false), BackupRetryPolicy.next(BackupOutcome.Success, 2, period))
    }

    @Test
    fun failedAttemptRetriesInFiveMinutes() {
        assertEquals(NextBackupRun(5, 1, false), BackupRetryPolicy.next(BackupOutcome.Failed, 0, period))
    }

    @Test
    fun retryOutcomeRetriesInFiveMinutes() {
        assertEquals(NextBackupRun(5, 1, false), BackupRetryPolicy.next(BackupOutcome.Retry, 0, period))
    }

    @Test
    fun interruptedAttemptRetriesInFiveMinutes() {
        assertEquals(NextBackupRun(5, 1, false), BackupRetryPolicy.next(BackupOutcome.Interrupted, 0, period))
    }

    @Test
    fun quotaErrorDoesNotRetry() {
        assertEquals(NextBackupRun(7 * 24 * 60, 0, false), BackupRetryPolicy.next(BackupOutcome.QuotaError, 1, period))
    }

    @Test
    fun signInErrorDoesNotRetry() {
        assertEquals(NextBackupRun(7 * 24 * 60, 0, false), BackupRetryPolicy.next(BackupOutcome.SignInError, 0, period))
    }

    @Test
    fun retryDelayGrowsByFiveMinutesPerFailure() {
        assertEquals(NextBackupRun(10, 2, false), BackupRetryPolicy.next(BackupOutcome.Failed, 1, period))
        assertEquals(NextBackupRun(15, 3, false), BackupRetryPolicy.next(BackupOutcome.Failed, 2, period))
        assertEquals(NextBackupRun(20, 4, false), BackupRetryPolicy.next(BackupOutcome.Failed, 3, period))
    }

    @Test
    fun fifthConsecutiveFailureGivesUpUntilNextRegularBackup() {
        assertEquals(NextBackupRun(7 * 24 * 60, 0, true), BackupRetryPolicy.next(BackupOutcome.Failed, 4, period))
    }
}
