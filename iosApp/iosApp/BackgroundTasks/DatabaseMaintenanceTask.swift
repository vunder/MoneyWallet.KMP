import BackgroundTasks
import SwiftUI
import ComposeApp

private let databaseMaintenanceAppRefresh = "ru.alexeystarchikov.moneywallet.database_maintenance"

private func scheduleDatabaseMaintenance() {
    BGTaskScheduler.shared.getPendingTaskRequests { requests in
        let item = requests.first {
            $0.identifier == databaseMaintenanceAppRefresh
        }
        guard (item != nil) else {
            let request = BGAppRefreshTaskRequest(identifier: databaseMaintenanceAppRefresh)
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
            let timeWhenStart = components.date!.advanced(by: 3600 * 24 * 2) // two days
            print("Maintenance will run at: \(timeWhenStart.formatted())")
            request.earliestBeginDate = timeWhenStart
            do {
                try BGTaskScheduler.shared.submit(request)

                let content = UNMutableNotificationContent()
                content.title = "database maintenance"
                content.body = "Will run at: \(timeWhenStart.formatted())"

                // show this notification five seconds from now
                let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 10.0, repeats: false)
                let request = UNNotificationRequest(identifier: "maintenanceReminderNotification", content: content, trigger: trigger)

                // add our notification request
                UNUserNotificationCenter.current().add(request)
            } catch {
                print("Could not schedule database maintenance task: \(error)")
            }
            return
        }

        print("Request for \(item?.identifier) already scheduled at \(item?.earliestBeginDate?.formatted() ?? "?")")
        let content = UNMutableNotificationContent()
        content.title = "database maintenance"
        content.body = "Request for \(item?.identifier) already scheduled at \(item?.earliestBeginDate?.formatted() ?? "?")"

        // show this notification five seconds from now
        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 15.0, repeats: false)
        let request = UNNotificationRequest(identifier: "maintenanceReminderNotification", content: content, trigger: trigger)

        // add our notification request
        UNUserNotificationCenter.current().add(request)
    }
}

private func cancelDatabaseMaintenance() {
    BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: databaseMaintenanceAppRefresh)
}

func registerDatabaseMaintenance() {
    BGTaskScheduler.shared.register(forTaskWithIdentifier: databaseMaintenanceAppRefresh, using: nil) { task in
        print("[BGTASK] Perform bg processing \(task.identifier)")
        guard let task = task as? BGAppRefreshTask else {
            return
        }
        IOSBackgroundRunnersKt.runDatabaseMaintenance()
        task.setTaskCompleted(success: true)
        scheduleDatabaseMaintenance()
    }
    IOSBackgroundWorkerHelperKt.scheduleDatabaseMaintenanceFunction = {
        scheduleDatabaseMaintenance()
    }
    IOSBackgroundWorkerHelperKt.cancelDatabaseMaintenanceFunction = {
        cancelDatabaseMaintenance()
    }
}
