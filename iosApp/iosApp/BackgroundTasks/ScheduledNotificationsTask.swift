import BackgroundTasks
import ComposeApp

private let scheduledTransactionsAppRefresh = "ru.alexeystarchikov.moneywallet.scheduled_transactions"

func scheduleScheduledTransactionsNotifications() {
    BGTaskScheduler.shared.getPendingTaskRequests { requests in
        let item = requests.first {
            $0.identifier == scheduledTransactionsAppRefresh
        }
        var recreate = false
        if (item?.earliestBeginDate != nil && item!.earliestBeginDate! < Date.now) {
            BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: scheduledTransactionsAppRefresh)
            recreate = true
        }
        if (item == nil || recreate) {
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
            print("Scheduled transactions will run in \(secondsToNextHour) + \(hoursToSkipInSeconds) seconds: \(timeWhenStart)")
            request.earliestBeginDate = timeWhenStart
            do {
                try BGTaskScheduler.shared.submit(request)
            } catch {
                print("Could not schedule scheduled transactions notifications task: \(error)")
            }
            return
        }

        print("Request for \(item?.identifier ?? "?") already scheduled for \(item?.earliestBeginDate?.timeIntervalSinceNow ?? 0) \(item?.earliestBeginDate?.formatted() ?? "?")")
    }
}

func registerScheduledTransactionsNotifications() {
    BGTaskScheduler.shared.register(forTaskWithIdentifier: scheduledTransactionsAppRefresh, using: nil) { task in
        print("[BGTASK] Perform bg processing \(task.identifier)")
        guard let task = task as? BGAppRefreshTask else {
            return
        }
        registerAppTracking()
        IOSBackgroundRunnersKt.runScheduledTransactions()
        task.setTaskCompleted(success: true)
        scheduleScheduledTransactionsNotifications()
    }
}
