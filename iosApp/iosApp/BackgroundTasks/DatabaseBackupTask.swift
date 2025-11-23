import BackgroundTasks
import SwiftUI
import ComposeApp

private let databaseBackupProcessing = "ru.alexeystarchikov.moneywallet.database_backup"
private let databaseBackupOnce = "ru.alexeystarchikov.moneywallet.database_backup_once"

private func scheduleDatabaseBackup(days: Int) {
    BGTaskScheduler.shared.getPendingTaskRequests { requests in
        let item = requests.first {
            $0.identifier == databaseBackupProcessing
        }
        guard (item != nil) else {
            let request = BGProcessingTaskRequest(identifier: databaseBackupProcessing)
            request.requiresNetworkConnectivity = true
            var timeWhenStart = Date.now
            if (days > 0) {
                timeWhenStart.addTimeInterval(3600 * 24 * Double(days)) // days after
            } else {
                timeWhenStart.addTimeInterval(5 * 60) // run in 5 minutes
            }
            print("Backup will run at: \(timeWhenStart.formatted())")
            request.earliestBeginDate = timeWhenStart
            do {
                try BGTaskScheduler.shared.submit(request)
            } catch {
                print("Could not schedule database backup task: \(error)")
            }
            return
        }

        print("Request for \(item?.identifier ?? "?") already scheduled at \(item?.earliestBeginDate?.formatted() ?? "?")")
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

private func cancelDatabaseBackup() {
    BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: databaseBackupProcessing)
}

func registerDatabaseBackup() {
    BGTaskScheduler.shared.register(forTaskWithIdentifier: databaseBackupProcessing, using: nil) { task in
        print("[BGTASK] Perform bg processing \(task.identifier)")
        guard let task = task as? BGProcessingTask else {
            return
        }
        let daysToNextRun = IOSBackgroundRunnersKt.runDatabaseBackup(periodic: true)
        task.setTaskCompleted(success: daysToNextRun > 0)
        scheduleDatabaseBackup(days: Int(abs(daysToNextRun)))
    }
    IOSBackupBackgroundJobKt.scheduleDatabaseBackupFunction = { (days: KotlinInt) in
        scheduleDatabaseBackup(days: days.intValue)
    }
    IOSBackupBackgroundJobKt.cancelDatabaseBackupFunction = {
        cancelDatabaseBackup()
    }
    registerSingleDatabaseBackup()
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
    IOSBackupBackgroundJobKt.launchDatabaseBackupFunction = {
        launchBackup()
    }
}
