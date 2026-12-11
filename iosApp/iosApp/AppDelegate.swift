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

    // Received notification when app is in the foreground: iOS hides it unless options are returned here
    func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification, withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void) {
        let content = notification.request.content
        print("Showed notification with: \(content.threadIdentifier)")
        let presentation = ForegroundNotificationPresentation.shared.resolve(
            threadIdentifier: content.threadIdentifier,
            presentation: content.userInfo[ForegroundNotificationPresentation.shared.KEY] as? String
        )
        var options: UNNotificationPresentationOptions = []
        if presentation.banner { options.insert(.banner) }
        if presentation.list { options.insert(.list) }
        if presentation.sound { options.insert(.sound) }
        completionHandler(options)
    }

    // Handle notification action
    func userNotificationCenter(_ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse, withCompletionHandler completionHandler: @escaping () -> Void) {
        print("Received notification with: \(response.notification.request.content.threadIdentifier)")
        if response.actionIdentifier == IOSDatabaseBackupNotifier.companion.CANCEL_ACTION {
            IOSBackupBackgroundJobKt.cancelSingleDatabaseBackup()
            completionHandler()
            return
        }
        guard let deepLink = response.notification.request.content.userInfo["deeplink"] as? String else {
            completionHandler()
            return
        }
        print("Will try to navigate to \(deepLink)")
        ExternalUriHandler.shared.onNewUri(uri: deepLink)
        completionHandler()
    }
}
