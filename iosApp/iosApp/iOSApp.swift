import SwiftUI
import ComposeApp
import AppCenter
import AppCenterAnalytics
import AppCenterCrashes
import MSAL
import Measure

class AppDelegate: NSObject, UIApplicationDelegate {
    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        guard let pListDict: [String: Any] = Bundle.main.infoDictionary else {
            fatalError("PList file not found")
        }
        let appCenterSecret = pListDict["APP_CENTER_SECRET"] as! String
        AppCenter.start(withAppSecret: appCenterSecret, services: [Crashes.self, Analytics.self])

        IOSAppTracerConfiguratorKt.measureInit(true, true)

        return true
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
        IOSAppTracerConfiguratorKt.appCenterAnalyticsEnabled = { (value: KotlinBoolean) -> Void in
            Analytics.enabled = value.boolValue
        }
        IOSAppTracerConfiguratorKt.appCenterCrashesEnabled = { (value: KotlinBoolean) -> Void in
            Crashes.enabled = value.boolValue
        }
        IOSAppTracerConfiguratorKt.trackErrorWithAppCenter = { (type: String, message: String, stackTrace: [String], properties: [String: String], attachments: [String: String]?) -> Void in
            let files: [ErrorAttachmentLog]? = attachments?.map { key, value in
                ErrorAttachmentLog.attachment(withText: value, filename: key)
            }
            Crashes.trackException(ExceptionModel(withType: type, exceptionMessage: message, stackTrace: stackTrace), properties: properties, attachments: files)
        }
        IOSAppTracerConfiguratorKt.trackThrowableWithAppCenter = { (throwable: KotlinThrowable, properties: [String: String], attachments: [String: String]?) -> Void in
            let files: [ErrorAttachmentLog]? = attachments?.map { key, value in
                ErrorAttachmentLog.attachment(withText: value, filename: key)
            }
            Crashes.trackError(throwable.asError(), properties: properties, attachments: files)
        }
        IOSAppTracerConfiguratorKt.trackEventWithAppCenter = { (eventName: String, properties: [String: String]) -> Void in
            Analytics.trackEvent(eventName, withProperties: properties)
        }

        IOSAppTracerConfiguratorKt.measureStop = {
            Measure.stop()
        }
        IOSAppTracerConfiguratorKt.measureStart = {
            Measure.start()
        }
        IOSAppTracerConfiguratorKt.measureInit = { (analyticReports: KotlinBoolean, crashReports: KotlinBoolean) -> Void in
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
        }
        IOSAppTracerConfiguratorKt.trackEventWithMeasure = { (name: String, attributes: [String: String]) -> Void in
            var attrs: [String: AttributeValue] = [:]
            for (key, value) in attributes {
                attrs[key] = AttributeValue.string(value)
            }
            Measure.trackEvent(
                name: name,
                attributes: attrs
            )
        }
        IOSAppTracerConfiguratorKt.trackErrorWithMeasure = { (error: KotlinThrowable, attributes: [String: String]) -> Void in
            var attrs: [String: AttributeValue] = [:]
            for (key, value) in attributes {
                attrs[key] = AttributeValue.string(value)
            }
            Measure.trackError(
                error.asError(),
                attributes: attrs,
                collectStackTraces: true
            )
        }
        IOSAppTracerConfiguratorKt.trackScreenWithMeasure = { (name: String) -> Void in
            Measure.trackScreenView(name)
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
