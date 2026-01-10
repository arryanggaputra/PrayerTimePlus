import Foundation
import CoreLocation
import Combine

class CompassManager: NSObject, ObservableObject, CLLocationManagerDelegate {
    private let locationManager = CLLocationManager()
    @Published var heading: Double = 0
    
    override init() {
        super.init()
        locationManager.delegate = self
        // True North requires location data
        locationManager.startUpdatingLocation()
        locationManager.startUpdatingHeading()
    }
    
    func locationManager(_ manager: CLLocationManager, didUpdateHeading newHeading: CLHeading) {
        // Use true heading if valid (>= 0), otherwise fallback to magnetic
        let headingToUse = newHeading.trueHeading >= 0 ? newHeading.trueHeading : newHeading.magneticHeading
        self.heading = headingToUse
    }
}
