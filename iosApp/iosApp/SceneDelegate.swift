import BackgroundTasks
import SwiftUI
import ComposeApp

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
