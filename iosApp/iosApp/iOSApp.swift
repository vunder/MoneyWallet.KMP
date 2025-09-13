import SwiftUI
import ComposeApp
import AppTrackingTransparency
import MSAL
import Measure

//class AppDelegate: NSObject, UIApplicationDelegate {
//    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
//
//        return true
//    }
//}

@main
struct iOSApp: App {
//    @UIApplicationDelegateAdaptor(AppDelegate.self) var appDelegate
    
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
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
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
                    }
                }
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
