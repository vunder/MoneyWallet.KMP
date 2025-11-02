import BackgroundTasks
import SwiftUI
import ComposeApp
import MSAL

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var appDelegate

    init() {
        registerAppRestart()
        registerAppTracking()
        registerShortcuts()
        registerBackgroundTasks()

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
}
