import ComposeApp

func registerPeriodicSynchronization() {
    IOSSynchronizationStatusProviderKt.schedulePeriodicSynchronizationFunction = { (hours: KotlinDouble) in
        markPeriodicSyncDue(hours: hours.doubleValue)
    }
    IOSSynchronizationStatusProviderKt.cancelPeriodicSynchronizationFunction = {
        clearPeriodicSyncDue()
    }
}
