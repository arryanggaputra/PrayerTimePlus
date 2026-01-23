import Foundation
import CoreLocation
import Combine

class CompassManager: NSObject, ObservableObject, CLLocationManagerDelegate {
    private let locationManager = CLLocationManager()
    @Published var heading: Double = 0
    
    // Smoothing properties
    private var previousHeading: Double?
    private let smoothingFactor: Double = 0.15 // Lower = smoother, Higher = more responsive
    
    override init() {
        super.init()
        locationManager.delegate = self
        locationManager.headingFilter = 1 // Only update if heading changes by at least 1 degree
        // True North requires location data
        locationManager.startUpdatingLocation()
        locationManager.startUpdatingHeading()
    }
    
    func locationManager(_ manager: CLLocationManager, didUpdateHeading newHeading: CLHeading) {
        // Use true heading if valid (>= 0), otherwise fallback to magnetic
        let rawHeading = newHeading.trueHeading >= 0 ? newHeading.trueHeading : newHeading.magneticHeading
        
        // Apply low-pass filter for smooth transitions
        var smoothedHeading: Double
        if let previous = previousHeading {
            // Handle angle wrapping (359° -> 1° should interpolate through 360°, not backwards)
            let diff = rawHeading - previous
            let adjustedDiff: Double
            
            if diff > 180 {
                adjustedDiff = diff - 360
            } else if diff < -180 {
                adjustedDiff = diff + 360
            } else {
                adjustedDiff = diff
            }
            
            smoothedHeading = (previous + adjustedDiff * smoothingFactor).truncatingRemainder(dividingBy: 360)
            if smoothedHeading < 0 {
                smoothedHeading += 360
            }
        } else {
            smoothedHeading = rawHeading
        }
        
        previousHeading = smoothedHeading
        self.heading = smoothedHeading
    }
}
