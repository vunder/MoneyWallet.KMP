import BackgroundTasks
import ComposeApp

private let appRefreshCoordinatorIdentifier = "ru.alexeystarchikov.moneywallet.app_refresh_coordinator"

private let legacyScheduledTransactionsIdentifier = "ru.alexeystarchikov.moneywallet.scheduled_transactions"
private let legacyDatabaseMaintenanceIdentifier = "ru.alexeystarchikov.moneywallet.database_maintenance"
private let legacyBackupTokenRefreshIdentifier = "ru.alexeystarchikov.moneywallet.database_backup.token_refresh"
private let legacySynchronizationIdentifier = "ru.alexeystarchikov.moneywallet.database_synchronization"

private let appRefreshMigrationDoneKey = "appRefreshCoordinatorMigrationDone"
private let scheduledTransactionsDueAtKey = "appRefresh.scheduledTransactionsDueAt"
private let periodicSyncDueAtKey = "appRefresh.periodicSyncDueAt"
private let backupTokenRefreshDueAtKey = "appRefresh.backupTokenRefreshDueAt"
private let databaseMaintenanceDueAtKey = "appRefresh.databaseMaintenanceDueAt"

let periodicSyncEnabledKey = "sync_enabled"
let periodicSyncHoursKey = "sync_hours"

private let minScheduleDelaySeconds: TimeInterval = 5 * 60
private let failureRetryDelaySeconds: TimeInterval = 15 * 60
private let scheduledTransactionsSuccessMask = 1
private let scheduledTransactionsSyncPerformedMask = 1 << 1

private func dueAt(for key: String) -> Date? {
    let timestamp = UserDefaults.standard.object(forKey: key) as? Double
    guard let timestamp else {
        return nil
    }
    return Date(timeIntervalSince1970: timestamp)
}

private func noDue(for key: String) -> Bool {
    return dueAt(for: key) == nil
}

private func setDueAt(_ date: Date?, for key: String) {
    if let date {
        UserDefaults.standard.set(date.timeIntervalSince1970, forKey: key)
    } else {
        UserDefaults.standard.removeObject(forKey: key)
    }
}

private func setLastRun(for key: String) {
    UserDefaults.standard.set(Date().timeIntervalSince1970, forKey: key)
}

private func setLastFailed(for key: String, value: Bool) {
    UserDefaults.standard.set(value, forKey: key)
}

private func nextTopOfHour(from date: Date) -> Date {
    let calendar = Calendar.current
    let thisHour = calendar.dateInterval(of: .hour, for: date)?.start ?? date
    return thisHour.addingTimeInterval(3600)
}

private func nextDatabaseMaintenanceDate(from date: Date) -> Date {
    let calendar = Calendar.current
    let components = DateComponents(
        calendar: calendar,
        timeZone: TimeZone.current,
        era: calendar.component(.era, from: date),
        year: calendar.component(.year, from: date),
        month: calendar.component(.month, from: date),
        day: calendar.component(.day, from: date),
        hour: 12
    )
    let base = components.date ?? date
    return base.addingTimeInterval(3600 * 24 * 2)
}

private func nextPeriodicSyncDate(from date: Date, hours: Double) -> Date {
    if hours > 0 {
        return date.addingTimeInterval(3600 * hours)
    }
    return date.addingTimeInterval(minScheduleDelaySeconds)
}

private func isDue(_ key: String, now: Date) -> Bool {
    guard let date = dueAt(for: key) else {
        return false
    }
    return date <= now
}

private func allDueDates() -> [Date] {
    [
        dueAt(for: scheduledTransactionsDueAtKey),
        dueAt(for: periodicSyncDueAtKey),
        dueAt(for: backupTokenRefreshDueAtKey),
        dueAt(for: databaseMaintenanceDueAtKey),
    ]
        .compactMap {
            $0
        }
}

private func migrateLegacyAppRefreshRequestsIfNeeded() {
    if UserDefaults.standard.bool(forKey: appRefreshMigrationDoneKey) {
        return
    }

    BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: legacyScheduledTransactionsIdentifier)
    BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: legacyDatabaseMaintenanceIdentifier)
    BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: legacyBackupTokenRefreshIdentifier)
    BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: legacySynchronizationIdentifier)

    UserDefaults.standard.set(true, forKey: appRefreshMigrationDoneKey)
}

private func ensureCoordinatorStateInitialized() {
    let now = Date()

    if dueAt(for: scheduledTransactionsDueAtKey) == nil {
        setDueAt(nextTopOfHour(from: now), for: scheduledTransactionsDueAtKey)
    }

    if dueAt(for: backupTokenRefreshDueAtKey) == nil {
        setDueAt(now.addingTimeInterval(3600), for: backupTokenRefreshDueAtKey)
    }

    if dueAt(for: databaseMaintenanceDueAtKey) == nil {
        setDueAt(nextDatabaseMaintenanceDate(from: now), for: databaseMaintenanceDueAtKey)
    }

    if UserDefaults.standard.bool(forKey: periodicSyncEnabledKey) {
        if dueAt(for: periodicSyncDueAtKey) == nil {
            let hours = UserDefaults.standard.double(forKey: periodicSyncHoursKey)
            setDueAt(nextPeriodicSyncDate(from: now, hours: hours), for: periodicSyncDueAtKey)
        }
    } else {
        setDueAt(nil, for: periodicSyncDueAtKey)
    }
}

func scheduleAppRefreshCoordinator(forceMinimumDelay: Bool = false) {
    migrateLegacyAppRefreshRequestsIfNeeded()
    ensureCoordinatorStateInitialized()

    let now = Date()
    let scheduleAt: Date
    if forceMinimumDelay {
        scheduleAt = now.addingTimeInterval(minScheduleDelaySeconds)
    } else {
        let dueDates = allDueDates()
        guard let earliestDueDate = dueDates.min() else {
            return
        }
        scheduleAt = max(earliestDueDate, now.addingTimeInterval(minScheduleDelaySeconds))
    }

    BGTaskScheduler.shared.getPendingTaskRequests { requests in
        let current = requests.first { $0.identifier == appRefreshCoordinatorIdentifier }
        if let currentDate = current?.earliestBeginDate, currentDate <= scheduleAt {
            return
        }

        BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: appRefreshCoordinatorIdentifier)

        let request = BGAppRefreshTaskRequest(identifier: appRefreshCoordinatorIdentifier)
        request.earliestBeginDate = scheduleAt
        do {
            try BGTaskScheduler.shared.submit(request)
            print("App refresh coordinator will run at: \(scheduleAt.formatted())")
        } catch {
            print("Could not schedule app refresh coordinator task: \(error)")
        }
    }
}

private func handleAppRefreshCoordinator(_ task: BGAppRefreshTask) {
    print("[BGTASK] Perform app refresh coordinator \(task.identifier)")
    UserDefaults.standard.set(Date().timeIntervalSince1970, forKey: "appCoordinatorLastRun")
    registerAppTracking()

    var expired = false
    task.expirationHandler = {
        expired = true
    }

    let now = Date()
    var anyFailure = false
    var shouldExecuteFurtherAction = false

    if isDue(scheduledTransactionsDueAtKey, now: now) && !expired {
        shouldExecuteFurtherAction = isDue(periodicSyncDueAtKey, now: now) || isDue(backupTokenRefreshDueAtKey, now: now) || isDue(databaseMaintenanceDueAtKey, now: now)
        let result = IOSBackgroundRunnersKt.runScheduledTransactions()
        let isSuccess = (Int(result) & scheduledTransactionsSuccessMask) != 0
        if isSuccess {
            setDueAt(nextTopOfHour(from: Date()), for: scheduledTransactionsDueAtKey)
        } else {
            anyFailure = true
            setDueAt(Date().addingTimeInterval(failureRetryDelaySeconds), for: scheduledTransactionsDueAtKey)
        }
        setLastRun(for: scheduledTransactionsDueAtKey + ".last-run")
        setLastFailed(for: scheduledTransactionsDueAtKey + ".last-run-failure", value: anyFailure)
    } else if isDue(periodicSyncDueAtKey, now: now) && !expired {
        shouldExecuteFurtherAction = isDue(backupTokenRefreshDueAtKey, now: now) || isDue(databaseMaintenanceDueAtKey, now: now)
        let hours = IOSSynchronizationStatusProviderKt.runPeriodicSynchronizationIteration()
        if hours > 0 {
            setDueAt(nextPeriodicSyncDate(from: Date(), hours: hours), for: periodicSyncDueAtKey)
        } else {
            setDueAt(nil, for: periodicSyncDueAtKey)
        }
        setLastRun(for: periodicSyncDueAtKey + ".last-run")
    } else if isDue(backupTokenRefreshDueAtKey, now: now) && !expired {
        shouldExecuteFurtherAction = isDue(databaseMaintenanceDueAtKey, now: now)
        if IOSBackgroundRunnersKt.runBackupTokenRefresh() {
            setDueAt(Date().addingTimeInterval(3600), for: backupTokenRefreshDueAtKey)
        } else {
            anyFailure = true
            setDueAt(Date().addingTimeInterval(failureRetryDelaySeconds), for: backupTokenRefreshDueAtKey)
        }
        setLastRun(for: backupTokenRefreshDueAtKey + ".last-run")
        setLastFailed(for: backupTokenRefreshDueAtKey + ".last-run-failure", value: anyFailure)
    } else if isDue(databaseMaintenanceDueAtKey, now: now) && !expired {
        if IOSBackgroundRunnersKt.runDatabaseMaintenance() {
            setDueAt(nextDatabaseMaintenanceDate(from: Date()), for: databaseMaintenanceDueAtKey)
        } else {
            anyFailure = true
            setDueAt(Date().addingTimeInterval(failureRetryDelaySeconds), for: databaseMaintenanceDueAtKey)
        }
        setLastRun(for: databaseMaintenanceDueAtKey + ".last-run")
        setLastFailed(for: databaseMaintenanceDueAtKey + ".last-run-failure", value: anyFailure)
    }

    if expired {
        anyFailure = true
    }

    task.setTaskCompleted(success: !anyFailure)
    scheduleAppRefreshCoordinator(forceMinimumDelay: shouldExecuteFurtherAction || expired)
}

func registerAppRefreshCoordinator() {
    migrateLegacyAppRefreshRequestsIfNeeded()
    ensureCoordinatorStateInitialized()

    BGTaskScheduler.shared.register(forTaskWithIdentifier: appRefreshCoordinatorIdentifier, using: nil) { task in
        guard let task = task as? BGAppRefreshTask else {
            return
        }
        handleAppRefreshCoordinator(task)
    }
}

func markScheduledTransactionsDue() {
    setDueAt(nextTopOfHour(from: Date()), for: scheduledTransactionsDueAtKey)
    scheduleAppRefreshCoordinator()
}

func markPeriodicSyncDue(hours: Double) {
    setDueAt(nextPeriodicSyncDate(from: Date(), hours: hours), for: periodicSyncDueAtKey)
    scheduleAppRefreshCoordinator()
}

func clearPeriodicSyncDue() {
    setDueAt(nil, for: periodicSyncDueAtKey)
    scheduleAppRefreshCoordinator()
}

func markBackupTokenRefreshDue() {
    if noDue(for: backupTokenRefreshDueAtKey) {
        setDueAt(Date().addingTimeInterval(3600), for: backupTokenRefreshDueAtKey)
        scheduleAppRefreshCoordinator()
    }
}

func clearBackupTokenRefreshDue() {
    setDueAt(nil, for: backupTokenRefreshDueAtKey)
    scheduleAppRefreshCoordinator()
}

func markDatabaseMaintenanceDue() {
    if noDue(for: databaseMaintenanceDueAtKey) {
        setDueAt(nextDatabaseMaintenanceDate(from: Date()), for: databaseMaintenanceDueAtKey)
        scheduleAppRefreshCoordinator()
    }
}

func clearDatabaseMaintenanceDue() {
    setDueAt(nil, for: databaseMaintenanceDueAtKey)
    scheduleAppRefreshCoordinator()
}
