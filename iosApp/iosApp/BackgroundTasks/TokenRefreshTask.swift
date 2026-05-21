import BackgroundTasks
import SwiftUI
import ComposeApp

private let databaseBackupTokenRefresh = "ru.alexeystarchikov.moneywallet.database_backup.token_refresh"

private func scheduleBackupTokenRefresh() {
    BGTaskScheduler.shared.getPendingTaskRequests { requests in
        let item = requests.first {
            $0.identifier == databaseBackupTokenRefresh
        }
        guard (item != nil) else {
            let request = BGAppRefreshTaskRequest(identifier: databaseBackupTokenRefresh)
            let timeWhenStart = Date.now.advanced(by: 3600) // hourly
            print("Backup token refresh will run at: \(timeWhenStart.formatted())")
            request.earliestBeginDate = timeWhenStart
            do {
                try BGTaskScheduler.shared.submit(request)
            } catch {
                print("Could not schedule backup token refresh task: \(error)")
            }
            return
        }

        print("Request for \(item?.identifier ?? "?") already scheduled at \(item?.earliestBeginDate?.formatted() ?? "?")")
    }
}

private func cancelBackupTokenRefresh() {
    BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: databaseBackupTokenRefresh)
}

func registerBackupTokenRefresh() {
    BGTaskScheduler.shared.register(forTaskWithIdentifier: databaseBackupTokenRefresh, using: nil) { task in
        print("[BGTASK] Perform bg processing \(task.identifier)")
        guard let task = task as? BGAppRefreshTask else {
            return
        }
        registerAppTracking()
        IOSBackgroundRunnersKt.runBackupTokenRefresh()
        task.setTaskCompleted(success: true)
        scheduleBackupTokenRefresh()
    }
    IOSTokenRefreshWorkerKt.scheduleBackupTokenRefreshFunction = {
        scheduleBackupTokenRefresh()
    }
    IOSTokenRefreshWorkerKt.cancelBackupTokenRefreshFunction = {
        cancelBackupTokenRefresh()
    }
}
