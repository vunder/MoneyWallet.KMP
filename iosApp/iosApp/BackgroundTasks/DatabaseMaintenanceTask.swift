import BackgroundTasks
import ComposeApp

private func scheduleDatabaseMaintenance() {
    markDatabaseMaintenanceDue()
}

private func cancelDatabaseMaintenance() {
    clearDatabaseMaintenanceDue()
}

func registerDatabaseMaintenance() {
    IOSBackgroundWorkerHelperKt.scheduleDatabaseMaintenanceFunction = {
        scheduleDatabaseMaintenance()
    }
    IOSBackgroundWorkerHelperKt.cancelDatabaseMaintenanceFunction = {
        cancelDatabaseMaintenance()
    }
}
