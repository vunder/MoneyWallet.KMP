import SwiftUI
import GoogleMaps

@main
struct iOSApp: App {
    init() {
        GMSServices.provideAPIKey("AIzaSyBFfaSgRiRmfe63BpYEZv2AjKLprYeGOF4")
    }
    
    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
