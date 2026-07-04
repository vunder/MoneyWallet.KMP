import BackgroundTasks
import ComposeApp

func registerBackgroundTasks() {
    print("Registering background task handlers")

    registerAppRefreshCoordinator()
    registerPeriodicDatabaseBackup()
    registerScheduledTransactionsNotifications()
    registerDatabaseMaintenance()
    registerBackupTokenRefresh()
    registerPeriodicSynchronization()
}
