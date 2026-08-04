import ComposeApp

func registerPeriodicSynchronization() {
    IOSSynchronizationStatusProviderKt.schedulePeriodicSynchronizationFunction = { (hours: KotlinDouble) in
        let hoursValue = hours.doubleValue
        let sync_enabled = UserDefaults.standard.bool(forKey: periodicSyncEnabledKey)
        let sync_hours = UserDefaults.standard.double(forKey: periodicSyncHoursKey)
        if (!sync_enabled || sync_hours != hoursValue) {
            UserDefaults.standard.set(true, forKey: periodicSyncEnabledKey)
            UserDefaults.standard.set(hoursValue, forKey: periodicSyncHoursKey)
            markPeriodicSyncDue(hours: hoursValue)
        }
    }
    IOSSynchronizationStatusProviderKt.cancelPeriodicSynchronizationFunction = {
        UserDefaults.standard.removeObject(forKey: periodicSyncEnabledKey)
        UserDefaults.standard.removeObject(forKey: periodicSyncHoursKey)
        clearPeriodicSyncDue()
    }
}
