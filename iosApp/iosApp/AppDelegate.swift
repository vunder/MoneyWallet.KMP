import BackgroundTasks
import SwiftUI
import ComposeApp
import AppTrackingTransparency

class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    func application(_ application: UIApplication, configurationForConnecting connectingSceneSession: UISceneSession,
                     options: UIScene.ConnectionOptions) -> UISceneConfiguration {
        let url = options.shortcutItem?.userInfo?["url"] as? String
        if (url != nil) {
            ExternalUriHandler.shared.onNewUri(uri: url!)
        }

        let config = UISceneConfiguration(name: nil, sessionRole: connectingSceneSession.role)
        config.delegateClass = SceneDelegate.self
        return config
    }

    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        if (ATTrackingManager.trackingAuthorizationStatus == .authorized) {
            AppTracker.shared.measureInit(analyticReports: true, crashReports: true)
        }
        return true
    }

    // Received notification when app is in the foreground - forward to notification center
    func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification, withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void) {
        print("Showed notification with: \(notification.request.content.threadIdentifier)")
        switch notification.request.content.threadIdentifier {
            case "schedule": completionHandler(UNNotificationPresentationOptions.banner)
            case "database-maintenance": completionHandler(UNNotificationPresentationOptions.banner)
            case "database-backup": completionHandler(UNNotificationPresentationOptions.banner)
            default: completionHandler(UNNotificationPresentationOptions.list)
        }
    }

    // Handle notification action
    func userNotificationCenter(_ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse, withCompletionHandler completionHandler: @escaping () -> Void) {
        print("Received notification with: \(response.notification.request.content.threadIdentifier)")
        guard let deepLink = response.notification.request.content.userInfo["deeplink"] as? String else {
            completionHandler()
            return
        }
        print("Will try to navigate to \(deepLink)")
        ExternalUriHandler.shared.onNewUri(uri: deepLink)
        completionHandler()
    }
}
