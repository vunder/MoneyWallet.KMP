import ComposeApp
import AppTrackingTransparency
import Measure

func registerAppTracking() {
    guard let pListDict: [String: Any] = Bundle.main.infoDictionary else {
        fatalError("PList file not found")
    }

    AppTracker.shared.setMeasureStop(callback: {
        print("[Measure.stop]")
        Measure.stop()
    })
    AppTracker.shared.setMeasureStart(callback: {
        print("[Measure.start]")
        Measure.start()
    })
    AppTracker.shared.setMeasureInit(callback: { (analyticReports: KotlinBoolean, crashReports: KotlinBoolean) -> Void in
        print("[Measure.init]: analyticReports=\(analyticReports) crashReports=\(crashReports)")
        if (!analyticReports.boolValue || !crashReports.boolValue) {
            print("[Measure.init]: stop to reconfigure")
            Measure.stop()
        }
        if (!analyticReports.boolValue && !crashReports.boolValue) {
            print("[Measure.init]: nothing to do")
            return
        }
        let config = BaseMeasureConfig(
            enableLogging: false,
            samplingRateForErrorFreeSessions: analyticReports.boolValue ? 1 : 0,
            traceSamplingRate: analyticReports.boolValue ? 1 : 0,
            coldLaunchSamplingRate: analyticReports.boolValue ? 1 : 0,
            warmLaunchSamplingRate: analyticReports.boolValue ? 1 : 0,
            hotLaunchSamplingRate: analyticReports.boolValue ? 1 : 0,
            userJourneysSamplingRate: analyticReports.boolValue ? 1 : 0,
            trackHttpHeaders: true,
            trackHttpBody: true,
            autoStart: crashReports.boolValue,
            screenshotMaskLevel: ScreenshotMaskLevel.sensitiveFieldsOnly
        )
        print("""
              [Measure.init]: config=
              samplingRateForErrorFreeSessions: \(analyticReports.boolValue ? 1 : 0),
              traceSamplingRate: \(analyticReports.boolValue ? 1 : 0),
              coldLaunchSamplingRate: \(analyticReports.boolValue ? 1 : 0),
              warmLaunchSamplingRate: \(analyticReports.boolValue ? 1 : 0),
              hotLaunchSamplingRate: \(analyticReports.boolValue ? 1 : 0),
              userJourneysSamplingRate: \(analyticReports.boolValue ? 1 : 0),
              autoStart: \(crashReports.boolValue),
              CFBundleShortVersionString=\(pListDict["CFBundleShortVersionString"] ?? "")
              CFBundleVersion=\(pListDict["CFBundleVersion"] ?? "")
              """)
        let measureApiKey = pListDict["MEASURE_API_KEY"] as! String
        let measureApiUrl = pListDict["MEASURE_API_URL"] as! String
        let clientInfo = ClientInfo(apiKey: measureApiKey, apiUrl: measureApiUrl)
        Measure.initialize(with: clientInfo, config: config)
        // if (crashReports.boolValue) {
        //     let foo: KotlinMutableDictionary<NSString, NSString> = [:]
        //     CrashesHelper_iosKt.fillDeviceProperties(foo)
        //     var attrs: [String: AttributeValue] = [:]
        //     for (k, v) in foo {
        //         let key = (k as? String) ?? ""
        //         let value = (v as? String) ?? ""
        //         attrs[key] = AttributeValue.string(value)
        //     }
        //     // Measure.onShake {
        //     //     Measure.launchBugReport(takeScreenshot: true, bugReportConfig: BugReportConfig.default, attributes: attrs)
        //     // }
        // } else {
        //     Measure.onShake(nil)
        // }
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
    AppTracker.shared.setTrackErrorWithMeasure(callback: { (error: KotlinThrowable, attributes: [String: String], description: String) -> Void in
        var attrs: [String: AttributeValue] = [:]
        for (key, value) in attributes {
            attrs[key] = AttributeValue.string(value)
        }
        Measure.trackError(
            error.asError(),
            attributes: attrs,
            collectStackTraces: true
        )
        Measure.trackBugReport(description: description, attributes: attrs)
    })
    AppTracker.shared.setTrackScreenWithMeasure(callback: { (name: String, attributes: [String: String]) -> Void in
        print("TrackScreenWithMeasure \(name)")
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
