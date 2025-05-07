import SwiftUI
import GoogleMaps
import ComposeApp

@main
struct iOSApp: App {
    init() {
        GMSServices.provideAPIKey("AIzaSyBFfaSgRiRmfe63BpYEZv2AjKLprYeGOF4")
        IOSAppServicesKt.restartIOSApplicationFunction = {
          restartIOSApplication()
        }
    }
    
    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}

func restartIOSApplication () {
    var localUserInfo: [AnyHashable : Any] = [:]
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