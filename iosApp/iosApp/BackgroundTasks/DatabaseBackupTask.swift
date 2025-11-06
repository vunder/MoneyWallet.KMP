import BackgroundTasks
import SwiftUI
import ComposeApp

private let databaseBackupProcessing = "ru.alexeystarchikov.moneywallet.database_backup"

private func scheduleDatabaseBackup(days: Int) {
    BGTaskScheduler.shared.getPendingTaskRequests { requests in
        let item = requests.first {
            $0.identifier == databaseBackupProcessing
        }
        guard (item != nil) else {
            let request = BGProcessingTaskRequest(identifier: databaseBackupProcessing)
            request.requiresNetworkConnectivity = true
            // Every hour
            let date = Date.now
            let calendar = Calendar.current
            let components = DateComponents.init(
                calendar: calendar,
                timeZone: TimeZone.current,
                era: calendar.component(.era, from: date),
                year: calendar.component(.year, from: date),
                month: calendar.component(.month, from: date),
                day: calendar.component(.day, from: date),
                hour: 12
            )
            let timeWhenStart = components.date!.advanced(by: 3600 * 24 * Double(days)) // days after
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

private func cancelDatabaseBackup() {
    BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: databaseBackupProcessing)
}

func registerDatabaseBackup() {
    BGTaskScheduler.shared.register(forTaskWithIdentifier: databaseBackupProcessing, using: nil) { task in
        print("[BGTASK] Perform bg processing \(task.identifier)")
        guard let task = task as? BGProcessingTask else {
            return
        }
        let daysToNextRun = IOSBackgroundRunnersKt.runDatabaseBackup()
        task.setTaskCompleted(success: true)
        scheduleDatabaseBackup(days: Int(daysToNextRun))
    }
    IOSBackupBackgroundJobKt.scheduleDatabaseBackupFunction = { (days: KotlinInt) in
        scheduleDatabaseBackup(days: days.intValue)
    }
    IOSBackupBackgroundJobKt.cancelDatabaseBackupFunction = {
        cancelDatabaseBackup()
    }
}
