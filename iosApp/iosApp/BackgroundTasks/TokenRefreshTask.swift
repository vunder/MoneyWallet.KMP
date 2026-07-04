import ComposeApp

func registerBackupTokenRefresh() {
    IOSTokenRefreshWorkerKt.scheduleBackupTokenRefreshFunction = {
        markBackupTokenRefreshDue()
    }
    IOSTokenRefreshWorkerKt.cancelBackupTokenRefreshFunction = {
        clearBackupTokenRefreshDue()
    }
}
