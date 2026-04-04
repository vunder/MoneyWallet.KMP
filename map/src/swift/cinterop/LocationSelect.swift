import UIKit
import SwiftUI
import MapKit
import Foundation

@objcMembers public class LocationSelectMapView: MKMapView, MKMapViewDelegate {
    public required init?(coder: NSCoder) {
        super.init(coder: coder)
    }

    override public init(frame: CGRect) {
        super.init(frame: frame)

        mapType = .standard
        isZoomEnabled = true
        isPitchEnabled = true
        showsUserLocation = true
//         showsUserTrackingButton = true

        let tapGesture = UITapGestureRecognizer(target: self, action: #selector(handleTap))
        addGestureRecognizer(tapGesture)
        
        delegate = self
    }
    
    private var latitude: Double? = nil
    private var longitude: Double? = nil
    private var annotation: MKPointAnnotation? = nil
    private var tapCallback: (() -> Void) = {}

    @objc func handleTap(gestureRecognizer: UITapGestureRecognizer) {
        let locationOnMap = gestureRecognizer.location(in: self)
        let coordinate = self.convert(locationOnMap, toCoordinateFrom: self)
        print("On tap coordinates: \(coordinate)")

//        if (annotation == nil) {
//            annotation = MKPointAnnotation()
//            addAnnotation(annotation!)
//        }
//        annotation?.coordinate = coordinate
//        annotation?.title = ""

        setCurrentPosition(lat: coordinate.latitude, lon: coordinate.longitude)
        tapCallback()
    }
    
    @objc public func setCurrentPosition(lat: Double, lon: Double) {
        print("setCurrentPosition \(lat) \(lon)")
        if (annotation == nil) {
            annotation = MKPointAnnotation()
            addAnnotation(annotation!)
        }
        annotation?.coordinate = CLLocationCoordinate2D(latitude: lat, longitude: lon)
        annotation?.title = ""

        self.latitude = lat
        self.longitude = lon
    }
    
    @objc public func setCameraPos(lat: Double, lon: Double) {
        print("setCameraPos \(lat) \(lon)")
        let mapCenter = CLLocationCoordinate2D(latitude: lat, longitude: lon)
        let mapCamera = MKMapCamera(lookingAtCenter: mapCenter, fromEyeCoordinate: mapCenter, eyeAltitude: 1000)
        setCamera(mapCamera, animated: true)
    }
    
    @objc public func setTempPos(lat: Double, lon: Double) {
        print("setTempPos \(lat) \(lon)")
        if (annotation == nil) {
            annotation = MKPointAnnotation()
            addAnnotation(annotation!)
        }
        annotation?.coordinate = CLLocationCoordinate2D(latitude: lat, longitude: lon)
        annotation?.title = "<auto>"
    }
    
    @objc public func hasMarker() -> ObjCBool {
        return ObjCBool((latitude != nil) && (longitude != nil))
    }

    @objc public func getLatitude() -> Double {
        return latitude ?? 0.0
    }

    @objc public func getLongitude() -> Double {
        return longitude ?? 0.0
    }

    @objc public func setCallback(callback: @escaping () -> Void) {
        tapCallback = callback
    }
}
