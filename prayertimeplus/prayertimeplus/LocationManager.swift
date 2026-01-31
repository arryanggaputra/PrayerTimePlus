import Foundation
import Combine
import CoreLocation
import WidgetKit

class LocationManager: NSObject, ObservableObject, CLLocationManagerDelegate {

    
    private let manager = CLLocationManager()
    
    @Published var location: CLLocation?
    @Published var diffLocation: String?
    @Published var authorizationStatus: CLAuthorizationStatus = .notDetermined
    
    override init() {
        super.init()
        manager.delegate = self
        manager.desiredAccuracy = kCLLocationAccuracyBest
    }
    
    func requestPermission() {
        manager.requestWhenInUseAuthorization()
    }
    
    func startUpdating() {
        manager.startUpdatingLocation()
    }
    
    func stopUpdating() {
        manager.stopUpdatingLocation()
    }
    
    private var lastGeocodedLocation: CLLocation?
    private var lastGeocodeTime: Date?
    
    func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let loc = locations.last else { return }
        self.location = loc
        
        // Rate limiting for reverse geocoding to prevent throttling
        let shouldGeocode: Bool
        if let lastLoc = lastGeocodedLocation, let lastTime = lastGeocodeTime {
            let distance = loc.distance(from: lastLoc)
            let timeElapsed = Date().timeIntervalSince(lastTime)
            
            // Only update if moved > 1000m OR time > 60s
            shouldGeocode = distance > 1000 || timeElapsed > 60
        } else {
            // First time
            shouldGeocode = true
        }
        
        if shouldGeocode {
            print("Requesting reverse geocoding... (Lat: \(loc.coordinate.latitude), Lon: \(loc.coordinate.longitude))")
            lastGeocodedLocation = loc
            lastGeocodeTime = Date()
            
            let geocoder = CLGeocoder()
            geocoder.reverseGeocodeLocation(loc) { placemarks, error in
                if let error = error {
                    print("Reverse geocoding failed: \(error.localizedDescription)")
                    return
                }
                
                if let place = placemarks?.first {
                    let city = place.locality ?? place.subAdministrativeArea ?? ""
                    let country = place.country ?? ""
                    if !city.isEmpty && !country.isEmpty {
                        self.diffLocation = "\(city), \(country)"
                        // Auto-save gps location
                        PrayerPreferences.saveGpsLocation(
                            latitude: loc.coordinate.latitude,
                            longitude: loc.coordinate.longitude,
                            city: city,
                            country: country,
                            timeZoneIdentifier: TimeZone.current.identifier
                        )
                        
                        // Force widget update
                        if #available(iOS 14.0, *) {
                            WidgetCenter.shared.reloadAllTimelines()
                        }
                    }
                }
            }
        }
    }
    
    func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        self.authorizationStatus = manager.authorizationStatus
        print("Location Authorization changed to: \(manager.authorizationStatus.rawValue)")
        
        switch manager.authorizationStatus {
        case .authorizedWhenInUse, .authorizedAlways:
            print("Location authorized, starting updates...")
            manager.startUpdatingLocation()
        case .denied, .restricted:
            print("Location access denied or restricted.")
        case .notDetermined:
            print("Location permission not determined yet.")
        @unknown default:
            break
        }
    }
    
    func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        print("Location Manager Error: \(error.localizedDescription)")
    }
}
