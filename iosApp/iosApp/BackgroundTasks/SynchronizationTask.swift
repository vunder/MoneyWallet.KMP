import BackgroundTasks
import ComposeApp

private func schedulePeriodicSynchronization(hours: Double) {
    markPeriodicSyncDue(hours: hours)
}

private func cancelPeriodicSynchronization() {
    clearPeriodicSyncDue()
}

func registerPeriodicSynchronization() {
    IOSSynchronizationStatusProviderKt.schedulePeriodicSynchronizationFunction = { (hours: KotlinDouble) in
        schedulePeriodicSynchronization(hours: hours.doubleValue)
    }
    IOSSynchronizationStatusProviderKt.cancelPeriodicSynchronizationFunction = {
        cancelPeriodicSynchronization()
    }
}
