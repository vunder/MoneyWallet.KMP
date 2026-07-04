import ComposeApp

func registerBackgroundTasks() {
    print("Registering background task handlers")

    registerAppRefreshCoordinator()
    registerPeriodicDatabaseBackup()
    registerDatabaseMaintenance()
    registerBackupTokenRefresh()
    registerPeriodicSynchronization()
}
