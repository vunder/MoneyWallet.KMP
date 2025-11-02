import SwiftUI
import ComposeApp

func registerShortcuts() {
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
}
