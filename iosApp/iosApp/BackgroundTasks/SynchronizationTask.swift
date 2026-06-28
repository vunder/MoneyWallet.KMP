import BackgroundTasks
import ComposeApp

private let synchronizationAppRefresh = "ru.alexeystarchikov.moneywallet.database_synchronization"

private func schedulePeriodicSynchronization(hours: Double) {
    BGTaskScheduler.shared.getPendingTaskRequests { requests in
        let item = requests.first {
            $0.identifier == synchronizationAppRefresh
        }
        guard (item != nil) else {
            let request = BGProcessingTaskRequest(identifier: synchronizationAppRefresh)
            request.requiresNetworkConnectivity = true
            if hours > 0 {
                request.earliestBeginDate = Date(timeIntervalSinceNow: 3600 * hours)  // hours after
            } else {
                request.earliestBeginDate = Date(timeIntervalSinceNow: 5 * 60)  // run in 5 minutes to retry on error or for the first run
            }
            print("Periodic sync will run at: \(request.earliestBeginDate!.formatted())")
            do {
                try BGTaskScheduler.shared.submit(request)
            } catch {
                print("Could not schedule periodic sync task: \(error)")
            }
            return
        }

        print("Request for \(item?.identifier ?? "?") already scheduled at \(item?.earliestBeginDate?.formatted() ?? "?")")
    }
}

private func cancelPeriodicSynchronization() {
    BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: synchronizationAppRefresh)
}

func registerPeriodicSynchronization() {
    BGTaskScheduler.shared.register(forTaskWithIdentifier: synchronizationAppRefresh, using: nil) { task in
        print("[BGTASK] Perform bg processing \(task.identifier)")
        guard let task = task as? BGAppRefreshTask else {
            return
        }
        registerAppTracking()
        let hours = IOSSynchronizationStatusProviderKt.runPeriodicSynchronizationIteration()
        task.setTaskCompleted(success: true)
        schedulePeriodicSynchronization(hours: hours)
    }
    IOSSynchronizationStatusProviderKt.schedulePeriodicSynchronizationFunction = { (hours: KotlinDouble) in
        schedulePeriodicSynchronization(hours: hours.doubleValue)
    }
    IOSSynchronizationStatusProviderKt.cancelPeriodicSynchronizationFunction = {
        cancelPeriodicSynchronization()
    }
}
