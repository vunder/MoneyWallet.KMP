import BackgroundTasks
import ComposeApp

private func scheduleBackupTokenRefresh() {
    markBackupTokenRefreshDue()
}

private func cancelBackupTokenRefresh() {
    clearBackupTokenRefreshDue()
}

func registerBackupTokenRefresh() {
    IOSTokenRefreshWorkerKt.scheduleBackupTokenRefreshFunction = {
        scheduleBackupTokenRefresh()
    }
    IOSTokenRefreshWorkerKt.cancelBackupTokenRefreshFunction = {
        cancelBackupTokenRefresh()
    }
}
