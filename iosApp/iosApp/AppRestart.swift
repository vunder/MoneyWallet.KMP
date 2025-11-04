import SwiftUI
import ComposeApp

func registerAppRestart() {
    IOSAppServicesKt.restartIOSApplicationFunction = {
        var localUserInfo: [AnyHashable: Any] = [:]
        localUserInfo["pushType"] = "restart"

        let content = UNMutableNotificationContent()
        content.title = "Configuration Update Complete"
        content.body = "Tap to reopen the application"
        content.sound = UNNotificationSound.default
        content.userInfo = localUserInfo
        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 0.5, repeats: false)

        let identifier = "com.domain.restart"
        let request = UNNotificationRequest.init(identifier: identifier, content: content, trigger: trigger)
        let center = UNUserNotificationCenter.current()

        center.add(request)
        exit(0)
    }
}
