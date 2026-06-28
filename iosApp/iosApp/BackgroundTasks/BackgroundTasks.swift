import BackgroundTasks
import ComposeApp

func registerBackgroundTasks() {
    print("Registering background task handlers")

    registerScheduledTransactionsNotifications()
    registerDatabaseMaintenance()
    registerPeriodicDatabaseBackup()
    registerBackupTokenRefresh()
    registerPeriodicSynchronization()
}
