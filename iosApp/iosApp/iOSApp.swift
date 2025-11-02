import BackgroundTasks
import SwiftUI
import ComposeApp
import AppTrackingTransparency
import MSAL
import Measure

class SceneDelegate: UIResponder, UIWindowSceneDelegate, ObservableObject {
    func windowScene(_ windowScene: UIWindowScene, performActionFor shortcutItem: UIApplicationShortcutItem,
                     completionHandler: @escaping (Bool) -> Void) {
        guard let url = shortcutItem.userInfo?["url"] as? String
        else {
            completionHandler(true)
            return
        }
        ExternalUriHandler.shared.onNewUri(uri: url)
        completionHandler(true)
    }
}

let oneTimeSyncTaskId = "ru.alexeystarchikov.moneywallet.database_synchronization_once"
let periodicSyncTaskId = "ru.alexeystarchikov.moneywallet.database_synchronization"
let scheduledTransactionsAppRefresh = "ru.alexeystarchikov.moneywallet.scheduled_transactions"

class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    func application(_ application: UIApplication, configurationForConnecting connectingSceneSession: UISceneSession,
                     options: UIScene.ConnectionOptions) -> UISceneConfiguration {
        let config = UISceneConfiguration(name: nil, sessionRole: connectingSceneSession.role)
        config.delegateClass = SceneDelegate.self
        return config
    }

    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        return true
    }

    // Received notification when app is in the foreground - forward to notification center
    func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification, withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void) {
        print("Showed notification with: \(notification.request.content.targetContentIdentifier)")
        completionHandler(UNNotificationPresentationOptions.badge)
    }

    // Handle notification action
    func userNotificationCenter(_ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse, withCompletionHandler completionHandler: @escaping () -> Void) {
        print("Received notification with: \(response.notification.request.content.targetContentIdentifier)")
        guard let deepLink = response.notification.request.content.userInfo["deeplink"] as? String else {
            completionHandler()
            return
        }
        print("Will try to navigate to \(deepLink)")
        ExternalUriHandler.shared.onNewUri(uri: deepLink)
        completionHandler()
    }
}

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var appDelegate

    init() {
        IOSAppServicesKt.restartIOSApplicationFunction = {
            restartIOSApplication()
        }

        guard let pListDict: [String: Any] = Bundle.main.infoDictionary else {
            fatalError("PList file not found")
        }

        AppTracker.shared.setMeasureStop(callback: {
            Measure.stop()
        })
        AppTracker.shared.setMeasureStart(callback: {
            Measure.start()
        })
        AppTracker.shared.setMeasureInit(callback: { (analyticReports: KotlinBoolean, crashReports: KotlinBoolean) -> Void in
            let config = BaseMeasureConfig(
                enableLogging: true,
                samplingRateForErrorFreeSessions: analyticReports.boolValue ? 1 : 0,
                traceSamplingRate: 1,
                trackHttpHeaders: true,
                trackHttpBody: true,
                autoStart: crashReports.boolValue,
                trackViewControllerLoadTime: true,
                screenshotMaskLevel: ScreenshotMaskLevel.allTextAndMedia
            )
            let measureApiKey = pListDict["MEASURE_API_KEY"] as! String
            let measureApiUrl = pListDict["MEASURE_API_URL"] as! String
            let clientInfo = ClientInfo(apiKey: measureApiKey, apiUrl: measureApiUrl)
            Measure.initialize(with: clientInfo, config: config)
        })
        AppTracker.shared.setTrackEventWithMeasure(callback: { (name: String, attributes: [String: String]) -> Void in
            var attrs: [String: AttributeValue] = [:]
            for (key, value) in attributes {
                attrs[key] = AttributeValue.string(value)
            }
            Measure.trackEvent(
                name: name,
                attributes: attrs
            )
        })
        AppTracker.shared.setTrackErrorWithMeasure(callback: { (error: KotlinThrowable, attributes: [String: String]) -> Void in
            var attrs: [String: AttributeValue] = [:]
            for (key, value) in attributes {
                attrs[key] = AttributeValue.string(value)
            }
            Measure.trackError(
                error.asError(),
                attributes: attrs,
                collectStackTraces: true
            )
        })
        AppTracker.shared.setTrackScreenWithMeasure(callback: { (name: String, attributes: [String: String]) -> Void in
            var attrs: [String: AttributeValue] = [:]
            for (key, value) in attributes {
                attrs[key] = AttributeValue.string(value)
            }
            Measure.trackScreenView(name, attributes: attrs)
        })
        IOSPermissionsControllerKt.requestAppTracking = { (callback: @escaping (KotlinBoolean?) -> KotlinUnit) -> Void in
            DispatchQueue.main.asyncAfter(deadline: .now() + 1.0) {
                print("[ATTrackingManager] will request permission")
                ATTrackingManager.requestTrackingAuthorization { status in
                    print("[ATTrackingManager] request result is \(status)")
                    if (status == .notDetermined) {
                        let _ = callback(nil)
                    } else {
                        let allowed = status == .authorized
                        let _ = callback(KotlinBoolean(bool: allowed))
                    }
                }
            }
        }

        IOSShortcutsProviderKt.createShortcut = { (title: String, subtitle: String?, data: [String: String]) -> UIApplicationShortcutItem in
            var info: [String: NSSecureCoding] = [:]
            for (key, value) in data {
                info[key] = value as NSSecureCoding
            }
            return UIApplicationShortcutItem(
                type: "AddTransactionAction",
                localizedTitle: title,
                localizedSubtitle: subtitle,
                icon: UIApplicationShortcutIcon(systemImageName: "plus"),
                userInfo: info
            )
        }
        IOSShortcutsProviderKt.updateShortcut = { (shortcut: UIApplicationShortcutItem, title: String, subtitle: String?, data: [String: String]) -> UIApplicationShortcutItem in
            guard let mutableShortcutItem = shortcut.mutableCopy() as? UIMutableApplicationShortcutItem
            else {
                preconditionFailure("Expected a UIMutableApplicationShortcutItem")
            }
            mutableShortcutItem.localizedTitle = title
            mutableShortcutItem.localizedSubtitle = subtitle
            var info: [String: NSSecureCoding] = [:]
            for (key, value) in data {
                info[key] = value as NSSecureCoding
            }
            mutableShortcutItem.userInfo = info
            return mutableShortcutItem
        }
        registerBackgroundTasks()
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
        scheduleScheduledTransactionsNotifications()
    }

    @Environment(\.scenePhase) private var phase

    var body: some Scene {
        WindowGroup {
            ContentView()
                .moniterWithMsr("ContentView")
                .onOpenURL { url in
                    // Process the URL.
                    guard let components = NSURLComponents(url: url, resolvingAgainstBaseURL: true)
                    else {
                        print("Invalid URL")
                        return
                    }

                    if (components.scheme == "msauth.ru.alexeystarchikov.moneywallet") {
                        MSALPublicClientApplication.handleMSALResponse(url, sourceApplication: nil)
                    } else if (components.scheme == "mwapp" && components.host == "oauth.yandex.ru") {
                        guard let params = components.queryItems
                        else {
                            print("Invalid URL or query missing")
                            return
                        }
                        print(params)

                        if let code = params.first(where: { $0.name == "code" })?.value {
                            IOSYALWrapperImplKt.notify(code: code)
                        } else {
                            print("code missing")
                        }
                    } else {
                        ExternalUriHandler.shared.onNewUri(uri: url.absoluteString)
                    }
                }
        }
        .onChange(of: phase) { newPhase in
            switch newPhase {
            case .background:
                print(".onChange .background")
                //scheduleScheduledTransactionsNotifications()
            default: break
            }
        }
    }

    func scheduleScheduledTransactionsNotifications() {
        BGTaskScheduler.shared.getPendingTaskRequests { requests in
            let item = requests.first {
                $0.identifier == scheduledTransactionsAppRefresh
            }
            guard (item != nil) else {
                let request = BGAppRefreshTaskRequest(identifier: scheduledTransactionsAppRefresh)
                // Every hour
                let date = Date.now
                let calendar = Calendar.current
                let minute = calendar.component(.minute, from: date)
                let second = calendar.component(.second, from: date)
                let hour = calendar.component(.hour, from: date)
                let hourFraction = Int(3600 * 0.8) // 0.8 hour
                let secondsToNextHour = (59 - minute) * 60 + (60 - second)
                var hoursToSkipInSeconds = 0
//                if (hour > 21) {
//                    // After 21 - scheduling to 8.8 next day
//                    hoursToSkipInSeconds = (hour - 22 + 8) * 3600 + hourFraction
//                } else if (hour < 8) {
//                    // Before 8 - scheduling to 8.8
//                    hoursToSkipInSeconds = (hour - 7) * 3600 + hourFraction
//                }
                let timeWhenStart = Date.now.addingTimeInterval(TimeInterval(secondsToNextHour + hoursToSkipInSeconds))
                print("Will run in \(secondsToNextHour) + \(hoursToSkipInSeconds) seconds: \(timeWhenStart)")
                request.earliestBeginDate = timeWhenStart
                do {
                    try BGTaskScheduler.shared.submit(request)
                } catch {
                    print("Could not schedule scheduled transactions notifications task: \(error)")
                }
                return
            }

            print("Request for \(scheduledTransactionsAppRefresh) already scheduled for \(item?.earliestBeginDate?.formatted() ?? "?")")
        }
    }

    private func registerBackgroundTasks() {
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
        BGTaskScheduler.shared.register(forTaskWithIdentifier: scheduledTransactionsAppRefresh, using: nil) { task in
            print("[BGTASK] Perform bg processing \(task.identifier)")
            guard let task = task as? BGAppRefreshTask else {
                return
            }
            ScheduledTransactionProcessorRunnerKt.run()
            task.setTaskCompleted(success: true)
            scheduleScheduledTransactionsNotifications()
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

    func handleSyncBackgroundTask(task: BGProcessingTask) {
        print("handleSyncBackgroundTask: \(task)")
        task.expirationHandler = {

        }
        IOSSynchronizationStatusProviderKt.processOnetimeSync()
        task.setTaskCompleted(success: true)
        scheduleOnetimeSyncTask()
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
