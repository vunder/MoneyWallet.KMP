import Foundation
import MapKit

class TransactionAnnotation: MKPointAnnotation {//}, CoordinateIdentifiable, Identifiable, Hashable {
    var Id: String = ""

    public init(coords: CLLocationCoordinate2D, id: String, name: String) {
        super.init()
        coordinate = coords
        title = name
        // subtitle = name
        Id = id
    }
}
