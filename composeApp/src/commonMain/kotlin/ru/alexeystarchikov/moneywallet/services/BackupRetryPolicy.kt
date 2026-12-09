package ru.alexeystarchikov.moneywallet.services

enum class BackupOutcome { Success, Retry, Failed, Interrupted, QuotaError, SignInError }

data class NextBackupRun(val delayMinutes: Int, val consecutiveFailures: Int, val gaveUp: Boolean)

object BackupRetryPolicy {
    const val RETRY_DELAY_MINUTES = 5
    const val MAX_ATTEMPTS = 5
    // longest delay a retry can get (before the last attempt); anything longer is a regular run
    const val MAX_RETRY_DELAY_MINUTES = RETRY_DELAY_MINUTES * (MAX_ATTEMPTS - 1)

    fun next(outcome: BackupOutcome, consecutiveFailures: Int, periodDays: Int): NextBackupRun {
        val regular = NextBackupRun(periodDays * 24 * 60, 0, false)
        return when (outcome) {
            // quota/sign-in would fail the same way on retry; the user must act first
            BackupOutcome.Success, BackupOutcome.QuotaError, BackupOutcome.SignInError -> regular
            BackupOutcome.Retry, BackupOutcome.Failed, BackupOutcome.Interrupted -> {
                val failures = consecutiveFailures + 1
                if (failures >= MAX_ATTEMPTS) regular.copy(gaveUp = true)
                else NextBackupRun(RETRY_DELAY_MINUTES * failures, failures, false)
            }
        }
    }
}
