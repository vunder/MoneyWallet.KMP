import BackgroundTasks
import SwiftUI
import ComposeApp

private let scheduledTransactionsAppRefresh = "ru.alexeystarchikov.moneywallet.scheduled_transactions"

func scheduleScheduledTransactionsNotifications() {
    BGTaskScheduler.shared.getPendingTaskRequests { requests in
        let item = requests.first {
            $0.identifier == scheduledTransactionsAppRefresh
        }
        guard (item != nil) else {
            let request = BGAppRefreshTaskRequest(identifier: scheduledTransactionsAppRefresh)
            // Every hour
            let date = Date.now
            let calendar = Calendar.current
            let minute = calendar.component(.minute, from: date)
            let second = calendar.component(.second, from: date)
//            let hour = calendar.component(.hour, from: date)
//            let hourFraction = Int(3600 * 0.8) // 0.8 hour
            let secondsToNextHour = (59 - minute) * 60 + (60 - second)
            let hoursToSkipInSeconds = 0
//                if (hour > 21) {
//                    // After 21 - scheduling to 8.8 next day
//                    hoursToSkipInSeconds = (hour - 22 + 8) * 3600 + hourFraction
//                } else if (hour < 8) {
//                    // Before 8 - scheduling to 8.8
//                    hoursToSkipInSeconds = (hour - 7) * 3600 + hourFraction
//                }
            let timeWhenStart = Date.now.addingTimeInterval(TimeInterval(secondsToNextHour + hoursToSkipInSeconds))
            print("Scheduned transactions will run in \(secondsToNextHour) + \(hoursToSkipInSeconds) seconds: \(timeWhenStart)")
            request.earliestBeginDate = timeWhenStart
            do {
                try BGTaskScheduler.shared.submit(request)

                let content = UNMutableNotificationContent()
                content.title = "scheduled notifications"
                content.body = "Will run in \(secondsToNextHour) + \(hoursToSkipInSeconds) seconds: \(timeWhenStart)"
                content.targetContentIdentifier = "request - \(secondsToNextHour)"

                // show this notification five seconds from now
                let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 10.0, repeats: false)
                let request = UNNotificationRequest(identifier: "reminderNotification", content: content, trigger: trigger)

                // add our notification request
                UNUserNotificationCenter.current().add(request)
            } catch {
                print("Could not schedule scheduled transactions notifications task: \(error)")
            }
            return
        }

        print("Request for \(item?.identifier) already scheduled for \(item?.earliestBeginDate?.timeIntervalSinceNow ?? 0) \(item?.earliestBeginDate?.formatted() ?? "?")")
        let content = UNMutableNotificationContent()
        content.title = "scheduled notifications"
        content.body = "Request for \(item?.identifier) already scheduled for \(item?.earliestBeginDate?.timeIntervalSinceNow ?? 0) \(item?.earliestBeginDate?.formatted() ?? "?")"
        content.targetContentIdentifier = "already - \(item?.earliestBeginDate?.timeIntervalSinceNow ?? 0)"
        content.userInfo["deeplink"] = "mwapp://main/schedule"

        // show this notification five seconds from now
        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 15.0, repeats: false)
        let request = UNNotificationRequest(identifier: "reminderNotification", content: content, trigger: trigger)

        // add our notification request
        UNUserNotificationCenter.current().add(request)
    }
}

func registerScheduledTransactionsNotifications() {
    BGTaskScheduler.shared.register(forTaskWithIdentifier: scheduledTransactionsAppRefresh, using: nil) { task in
        print("[BGTASK] Perform bg processing \(task.identifier)")
        guard let task = task as? BGAppRefreshTask else {
            return
        }
        IOSBackgroundRunnersKt.runScheduledTransactions()
        task.setTaskCompleted(success: true)
        scheduleScheduledTransactionsNotifications()
    }
}
