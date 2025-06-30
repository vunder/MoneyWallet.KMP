import UIKit
import SwiftUI
import MapKit
import Foundation

@objcMembers public class TransactionsOnMapView: MKMapView, MKMapViewDelegate {
    public required init?(coder: NSCoder) {
        super.init(coder: coder)
    }

    override public init(frame: CGRect) {
        super.init(frame: frame)

        mapType = .standard
        isZoomEnabled = true
        isPitchEnabled = true
        showsUserLocation = true

        // let tapGesture = UITapGestureRecognizer(target: self, action: #selector(handleTap))
        // addGestureRecognizer(tapGesture)

        delegate = self
    }

    private var changeRegionCallback: ((Double, Double, Double, Double) -> Void)? = nil

    public func mapView(_ mapView: MKMapView, regionDidChangeAnimated: Bool) {
        print("mapView regionDidChangeAnimated \(regionDidChangeAnimated) \(mapView.region)")

        changeRegionCallback?(
            Double(mapView.region.center.latitude - mapView.region.span.latitudeDelta / 2),
            Double(mapView.region.center.longitude - mapView.region.span.longitudeDelta / 2),
            Double(mapView.region.center.latitude + mapView.region.span.latitudeDelta / 2),
            Double(mapView.region.center.longitude + mapView.region.span.longitudeDelta / 2)
        )
    }

    @objc public func setChangeRegion(callback: @escaping (Double, Double, Double, Double) -> Void) {
        changeRegionCallback = callback
    }

    @objc public func resetChangeRegionCallback() {
        changeRegionCallback = nil
    }

    @objc public func setCameraPos(lat: Double, lon: Double) {
        print("setCameraPos \(lat) \(lon)")
        let mapCenter = CLLocationCoordinate2D(latitude: lat, longitude: lon)
        let mapCamera = MKMapCamera(lookingAtCenter: mapCenter, fromEyeCoordinate: mapCenter, eyeAltitude: 1000)
        setCamera(mapCamera, animated: true)
    }
}
