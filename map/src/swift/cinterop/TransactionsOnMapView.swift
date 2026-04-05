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
    private var transactionTapCallback: ((String) -> Void)? = nil
    private let annotationReuseId: String = UUID().uuidString

    public func mapView(_ mapView: MKMapView, regionDidChangeAnimated: Bool) {
        print("mapView regionDidChangeAnimated \(regionDidChangeAnimated) \(mapView.region)")

        changeRegionCallback?(
            Double(mapView.region.center.latitude - mapView.region.span.latitudeDelta / 2),
            Double(mapView.region.center.longitude - mapView.region.span.longitudeDelta / 2),
            Double(mapView.region.center.latitude + mapView.region.span.latitudeDelta / 2),
            Double(mapView.region.center.longitude + mapView.region.span.longitudeDelta / 2)
        )
    }

    // public func mapView(_ mapView: MKMapView, didSelect: MKAnnotationView) {
    //     print("mapView didSelect \(didSelect)")
    //     if let transactionAnnotation = didSelect.annotation as? TransactionAnnotation {
    //         print("transaction select \(transactionAnnotation.Id)")
    //     }
    // }

    public func mapView(_ mapView: MKMapView, viewFor annotation: MKAnnotation) -> MKAnnotationView? {
        guard annotation is TransactionAnnotation else {
            return nil
        }
        var annotationView = mapView.dequeueReusableAnnotationView(withIdentifier: annotationReuseId)
        if annotationView == nil {
            annotationView = MKMarkerAnnotationView(annotation: annotation, reuseIdentifier: annotationReuseId)
            // annotationView = MKPinAnnotationView(annotation: annotation, reuseIdentifier: annotationReuseId)
            annotationView?.canShowCallout = true
            let btn = UIButton(type: .detailDisclosure)
            annotationView?.rightCalloutAccessoryView = btn
        } else {
            annotationView?.annotation = annotation
        }

        return annotationView
    }

    public func mapView(_ mapView: MKMapView, annotationView view: MKAnnotationView, calloutAccessoryControlTapped control: UIControl) {
        print("mapView annotationView view \(view)")
        guard let transactionAnnotation = view.annotation as? TransactionAnnotation else {
            return
        }
        print("Id=\(transactionAnnotation.Id)")
        transactionTapCallback?(transactionAnnotation.Id)
    }

    public func mapView(_ mapView: MKMapView, rendererFor overlay: MKOverlay) -> MKOverlayRenderer {
        if overlay is ImageOverlay {
            return ImageOverlayRenderer(overlay: overlay)
        }
        return MKOverlayRenderer(overlay: overlay)
    }

    @objc public func setChangeRegion(callback: @escaping (Double, Double, Double, Double) -> Void) {
        changeRegionCallback = callback
    }

    @objc public func setTransactionTap(callback: @escaping (String) -> Void) {
        transactionTapCallback = callback
    }

    @objc public func resetCallbacks() {
        changeRegionCallback = nil
    }

    @objc public func setCameraPos(lat: Double, lon: Double) {
        print("setCameraPos \(lat) \(lon)")
        let mapCenter = CLLocationCoordinate2D(latitude: lat, longitude: lon)
        let mapCamera = MKMapCamera(lookingAtCenter: mapCenter, fromEyeCoordinate: mapCenter, eyeAltitude: 1000)
        setCamera(mapCamera, animated: true)
    }

    @objc public func restoreCameraPos(lat: Double, lon: Double, dist: Double) {
        print("restoreCameraPos \(lat) \(lon) \(dist)")
        let mapCenter = CLLocationCoordinate2D(latitude: lat, longitude: lon)
        let mapCamera = MKMapCamera(lookingAtCenter: mapCenter, fromEyeCoordinate: mapCenter, eyeAltitude: dist)
        setCamera(mapCamera, animated: false)
    }

    @objc public func addNewAnnotation(lat: Double, lon: Double, id: String, name: String) {
        let coords = CLLocationCoordinate2D(latitude: lat, longitude: lon)
        let annotation = TransactionAnnotation(coords: coords, id: id, name: name)
        addAnnotation(annotation)
    }

    @objc public func addHeatOverlay(locations: [CLLocation]) {
        guard let image = LFHeatMap.heatMap(for: self, boost: 1.0, locations: locations, weights: nil) else {
            return
        }
        // let existingOverlay = overlays.filter {
        //     $0 is ImageOverlay
        // }
        // .first as? ImageOverlay
        // if (existingOverlay != nil) {
        //     // existingOverlay?.image = image
        //     existingOverlay?.update(image: image, rect: self.visibleMapRect)
        //     self.renderer(for: existingOverlay!)?.setNeedsDisplay()
        // } else {
        //     let overlay = ImageOverlay(image: image, rect: self.visibleMapRect)
        //     addOverlay(overlay)
        // }
        // Always recreate overlay since did not find a way to refresh an existing one
        let existingOverlays = overlays.filter {
            $0 is ImageOverlay
        }
        removeOverlays(existingOverlays)
        let overlay = ImageOverlay(image: image, rect: self.visibleMapRect)
        addOverlay(overlay)
    }

    @objc public func clearAnnotations() {
        removeAnnotations(annotations)
    }

    @objc public func clearOverlays() {
        removeOverlays(overlays)
    }

    @objc public func triggerCurrentRegion() {
        changeRegionCallback?(
            Double(region.center.latitude - region.span.latitudeDelta / 2),
            Double(region.center.longitude - region.span.longitudeDelta / 2),
            Double(region.center.latitude + region.span.latitudeDelta / 2),
            Double(region.center.longitude + region.span.longitudeDelta / 2)
        )
    }
}
