import BackgroundTasks
import ComposeApp

let oneTimeSyncTaskId = "ru.alexeystarchikov.moneywallet.database_synchronization_once"
let periodicSyncTaskId = "ru.alexeystarchikov.moneywallet.database_synchronization"

func registerBackgroundTasks() {
    print("Registering background task handlers")
    BGTaskScheduler.shared.register(forTaskWithIdentifier: oneTimeSyncTaskId, using: nil) { task in
        print("[BGTASK] Perform bg processing \(task.identifier)")
        guard let task = task as? BGProcessingTask else {
            return
        }
        handleSyncBackgroundTask(task: task)
    }
    BGTaskScheduler.shared.register(forTaskWithIdentifier: periodicSyncTaskId, using: nil) { task in
        print("[BGTASK] Perform bg processing \(task.identifier)")
        guard let task = task as? BGProcessingTask else {
            return
        }
        handleSyncBackgroundTask(task: task)
    }

    registerScheduledTransactionsNotifications()
    registerDatabaseMaintenance()

    IOSSynchronizationStatusProviderKt.triggerOnetimeSync = {
        print("calling triggerOnetimeSync in swift")
        let request = BGProcessingTaskRequest(identifier: oneTimeSyncTaskId)
        // Fetch no earlier than 15 minutes from now.
        //        request.earliestBeginDate = Date(timeIntervalSinceNow: 15 * 60)
//            request.earliestBeginDate = Date(timeIntervalSinceNow: 5)
//            request.requiresNetworkConnectivity = true
        do {
            try BGTaskScheduler.shared.submit(request)
        } catch {
            print("Could not schedule processing task: \(error)")
        }

    }
}

private func scheduleOnetimeSyncTask() {
    print("scheduling onetime task")
    let request = BGProcessingTaskRequest(identifier: oneTimeSyncTaskId)
    // Fetch no earlier than 15 minutes from now.
//        request.earliestBeginDate = Date(timeIntervalSinceNow: 15 * 60)
    request.earliestBeginDate = Date(timeIntervalSinceNow: 10)
    request.requiresNetworkConnectivity = true

    do {
        try BGTaskScheduler.shared.submit(request)
    } catch {
        print("Could not schedule processing task: \(error)")
    }
}

private func handleSyncBackgroundTask(task: BGProcessingTask) {
    print("handleSyncBackgroundTask: \(task)")
    task.expirationHandler = {

    }
    IOSSynchronizationStatusProviderKt.processOnetimeSync()
    task.setTaskCompleted(success: true)
    scheduleOnetimeSyncTask()
}
