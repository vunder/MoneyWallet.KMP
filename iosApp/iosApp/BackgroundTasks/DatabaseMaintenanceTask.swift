import ComposeApp

func registerDatabaseMaintenance() {
    IOSBackgroundWorkerHelperKt.scheduleDatabaseMaintenanceFunction = {
        markDatabaseMaintenanceDue()
    }
    IOSBackgroundWorkerHelperKt.cancelDatabaseMaintenanceFunction = {
        clearDatabaseMaintenanceDue()
    }
}
