import MapKit

class ImageOverlay: NSObject, MKOverlay {
    var image: UIImage
    public let boundingMapRect: MKMapRect
    public let coordinate: CLLocationCoordinate2D

    init(image: UIImage, rect: MKMapRect) {
        self.image = image
        self.boundingMapRect = rect
        self.coordinate = MKMapPoint(x: rect.midX, y: rect.midY).coordinate
    }
}
