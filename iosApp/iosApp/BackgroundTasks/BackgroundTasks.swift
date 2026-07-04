import BackgroundTasks
import ComposeApp

func registerBackgroundTasks() {
    print("Registering background task handlers")

    registerAppRefreshCoordinator()
    registerPeriodicDatabaseBackup()
    registerDatabaseMaintenance()
    registerBackupTokenRefresh()
    registerPeriodicSynchronization()

    BGTaskScheduler.shared.getPendingTaskRequests { requests in
        print("There is \(requests.count) requests")
    }
}
