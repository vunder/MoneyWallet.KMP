import ComposeApp

func registerPeriodicSynchronization() {
    IOSSynchronizationStatusProviderKt.schedulePeriodicSynchronizationFunction = { (hours: KotlinDouble) in
        let hoursValue = hours.doubleValue
        let sync_enabled = UserDefaults.standard.bool(forKey: "sync_enabled")
        let sync_hours = UserDefaults.standard.double(forKey: "sync_hours")
        if (!sync_enabled || sync_hours != hoursValue) {
            UserDefaults.standard.set(true, forKey: "sync_enabled")
            UserDefaults.standard.set(hoursValue, forKey: "sync_hours")
            markPeriodicSyncDue(hours: hoursValue)
        }
    }
    IOSSynchronizationStatusProviderKt.cancelPeriodicSynchronizationFunction = {
        UserDefaults.standard.removeObject(forKey: "sync_enabled")
        UserDefaults.standard.removeObject(forKey: "sync_hours")
        clearPeriodicSyncDue()
    }
}
