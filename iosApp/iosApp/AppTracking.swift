import ComposeApp
import AppTrackingTransparency
import Measure

// KSCrash (inside Measure) swaps __cxa_throw by default; every Kotlin exception then pays a dladdr()
// lookup, and mass coroutine cancellation on screen close freezes the main thread ~1s.
// shortcut: private KSCrash C API, remove once Measure sets enableSwapCxaThrow = false upstream.
@_silgen_name("ksct_swapReset")
private func ksct_swapReset()

func registerAppTracking() {
    guard let pListDict: [String: Any] = Bundle.main.infoDictionary else {
        fatalError("PList file not found")
    }

    MainViewControllerKt.nsUncaughtExceptionHandler = { (exception: NSException, attributes: [String: String]) -> Void in
        let attrs = createAttributes(attributes: attributes)
        Measure.trackError(exception, attributes: attrs)
    }
    AppTracker.shared.setMeasureStop(callback: {
        print("[Measure.stop]")
        Measure.stop()
    })
    AppTracker.shared.setMeasureStart(callback: {
        print("[Measure.start]")
        Measure.start()
        ksct_swapReset()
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
            autoStart: crashReports.boolValue || analyticReports.boolValue,
            enableFullCollectionMode: analyticReports.boolValue
        )
        print("""
              [Measure.init]: config=
              autoStart: \(crashReports.boolValue),
              enableFullCollectionMode: \(analyticReports.boolValue),
              CFBundleShortVersionString=\(pListDict["CFBundleShortVersionString"] ?? "")
              CFBundleVersion=\(pListDict["CFBundleVersion"] ?? "")
              """)
        let measureApiKey = pListDict["MEASURE_API_KEY"] as! String
        let measureApiUrl = pListDict["MEASURE_API_URL"] as! String
        let clientInfo = ClientInfo(apiKey: measureApiKey, apiUrl: measureApiUrl)
        Measure.initialize(with: clientInfo, config: config)
        ksct_swapReset()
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
        let attrs = createAttributes(attributes: attributes)
        Measure.trackEvent(
            name: name,
            attributes: attrs
        )
    })
    AppTracker.shared.setTrackErrorWithMeasure(callback: { (error: KotlinThrowable, attributes: [String: String], description: String) -> Void in
        let attrs = createAttributes(attributes: attributes)
        Measure.trackError(error.asError(), attributes: attrs)
        Measure.trackBugReport(description: description, attachments: createAttributeAttachments(attributes: attributes), attributes: attrs)
        Measure.trackError(NSException(name: NSExceptionName(error.message ?? "exception"), reason: error.description()), attributes: attrs)
    })
    AppTracker.shared.setTrackScreenWithMeasure(callback: { (name: String, attributes: [String: String]) -> Void in
        print("TrackScreenWithMeasure \(name)")
        let attrs = createAttributes(attributes: attributes)
        Measure.trackScreenView(name, attributes: attrs)
    })
    AppTracker.shared.setCreateSpan(callback: { (name: String) -> TraceSpan in
        return IOSSpan(span: Measure.startSpan(name: name, timestamp: Measure.getCurrentTime()))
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

private class IOSSpan: TraceSpan {
    private var s: Span

    required init(span: Span) {
        s = span
    }

    func checkpoint(name: String) {
        s.setCheckpoint(name)
    }

    func end(ok: Bool) {
        s.setStatus(ok ? .ok : .error).end(timestamp: Measure.getCurrentTime())
    }

    func startNew(name: String) -> any TraceSpan {
        return IOSSpan(span: Measure.startSpan(name: name, timestamp: Measure.getCurrentTime()).setParent(s))
    }

    func close() {
        if (!s.hasEnded()) {
            s.setStatus(.unset).end(timestamp: Measure.getCurrentTime())
        }
    }

    func setAttribute(key: String, value: String) {
        s.setAttribute(key, value: value)
    }
}

private func createAttributes(attributes: [String: String]) -> [String: AttributeValue] {
    var attrs: [String: AttributeValue] = [:]
    for (key, original) in attributes {
        let value: String
        if original.count > 255 {
            value = String(original.prefix(255))
        } else {
            value = original
        }
        attrs[key] = AttributeValue.string(value)
    }
    return attrs
}

private func createAttributeAttachments(attributes: [String: String]) -> [MsrAttachment] {
    do {
        let data = try JSONSerialization.data(withJSONObject: attributes, options: [])
        let attachment = MsrAttachment(name: "attributes", type: AttachmentType.layoutSnapshotJson, size: Int64(data.count), id: UUID().uuidString, bytes: data)
        return [attachment]
    } catch {
        return []
    }
}
