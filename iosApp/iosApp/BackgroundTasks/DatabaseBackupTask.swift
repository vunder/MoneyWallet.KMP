import BackgroundTasks
import ComposeApp

private let databaseBackupProcessing = "ru.alexeystarchikov.moneywallet.database_backup"
private let databaseBackupOnce = "ru.alexeystarchikov.moneywallet.database_backup_once"

private func schedulePeriodicDatabaseBackup(days: Int) {
    BGTaskScheduler.shared.getPendingTaskRequests { requests in
        let item = requests.first {
            $0.identifier == databaseBackupProcessing
        }
        guard (item != nil) else {
            let request = BGProcessingTaskRequest(identifier: databaseBackupProcessing)
            request.requiresNetworkConnectivity = true
            if (days > 0) {
                request.earliestBeginDate = Date(timeIntervalSinceNow: 3600 * 24 * Double(days)) // days after
            } else {
                request.earliestBeginDate = Date(timeIntervalSinceNow: 5 * 60) // run in 5 minutes to retry on error or for the first run
            }
            print("Periodic backup will run at: \(request.earliestBeginDate!.formatted())")
            do {
                try BGTaskScheduler.shared.submit(request)
            } catch {
                print("Could not schedule periodic database backup task: \(error)")
            }
            return
        }

        print("Request for \(item?.identifier ?? "?") already scheduled at \(item?.earliestBeginDate?.formatted() ?? "?")")
    }
}

// Replaces any pending request: the result of the attempt that just ran decides the next run
private func submitPeriodicDatabaseBackup(minutes: Int) {
    let request = BGProcessingTaskRequest(identifier: databaseBackupProcessing)
    request.requiresNetworkConnectivity = true
    request.earliestBeginDate = Date(timeIntervalSinceNow: 60 * Double(minutes))
    print("Periodic backup will run at: \(request.earliestBeginDate!.formatted())")
    do {
        try BGTaskScheduler.shared.submit(request)
    } catch {
        print("Could not schedule periodic database backup task: \(error)")
    }
}

private func launchBackup() {
    print("[launchBackup] will try to launch backup")
    BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: databaseBackupOnce)
    BGTaskScheduler.shared.getPendingTaskRequests { requests in
        let item = requests.first {
            $0.identifier == databaseBackupOnce
        }
        guard (item != nil) else {
            if #available(iOS 26.0, *) {
                let request = BGContinuedProcessingTaskRequest(identifier: databaseBackupOnce, title: "Database backup", subtitle: "")
                // request.requiresNetworkConnectivity = true
                // request.earliestBeginDate = Date(timeIntervalSinceNow: 10)//10 secs after
                do {
                    print("[launchBackup] queuing new request: \(request)")
                    try BGTaskScheduler.shared.submit(request)
                } catch {
                    print("Could launch database backup task: \(error)")
                }
            }
            return
        }

        print("Request for \(item?.identifier ?? "?") already scheduled at \(item?.earliestBeginDate?.formatted() ?? "?")")
    }
}

private func cancelPeriodicDatabaseBackup() {
    BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: databaseBackupProcessing)
}

func registerPeriodicDatabaseBackup() {
    BGTaskScheduler.shared.register(forTaskWithIdentifier: databaseBackupProcessing, using: nil) { task in
        print("[BGTASK] Perform bg processing \(task.identifier)")
        guard let task = task as? BGProcessingTask else {
            return
        }
        task.expirationHandler = {
            // safety net: if cleanup outlives the grace period and iOS kills the app, a retry is still pending
            submitPeriodicDatabaseBackup(minutes: 5)
            // runDatabaseBackup returns once the attempt is discarded; completion and rescheduling happen below, once
            IOSBackgroundRunnersKt.cancelDatabaseBackup()
        }
        registerAppTracking()
        let minutesToNextRun = IOSBackgroundRunnersKt.runDatabaseBackup(periodic: true)
        task.setTaskCompleted(success: minutesToNextRun > 20) // 20 = BackupRetryPolicy.MAX_RETRY_DELAY_MINUTES
        submitPeriodicDatabaseBackup(minutes: Int(minutesToNextRun))
    }
    IOSBackupBackgroundJobKt.scheduleDatabaseBackupFunction = { (days: KotlinInt) in
        schedulePeriodicDatabaseBackup(days: days.intValue)
    }
    IOSBackupBackgroundJobKt.cancelDatabaseBackupFunction = {
        cancelPeriodicDatabaseBackup()
    }
    // registerSingleDatabaseBackup()
}

func registerSingleDatabaseBackup() {
    BGTaskScheduler.shared.register(forTaskWithIdentifier: databaseBackupOnce, using: nil) { task in
        print("[BGTASK] Perform bg processing \(task.identifier)")
        if #available(iOS 26.0, *) {
            guard let task = task as? BGContinuedProcessingTask else {
                return
            }
            let res = IOSBackgroundRunnersKt.runDatabaseBackup(periodic: false)
            task.setTaskCompleted(success: res > 0)
            return
        }
        task.setTaskCompleted(success: true)
    }
}
