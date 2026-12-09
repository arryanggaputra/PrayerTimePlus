import Foundation
import CoreLocation
import Combine

final class CompassManager: NSObject, ObservableObject, CLLocationManagerDelegate {
    private let locationManager = CLLocationManager()

    @Published private(set) var heading: Double = 0

    // MARK: - Smoothing config
    private var filteredHeading: Double?
    private let alpha: Double = 0.07   // 0.05–0.1 = smooth & stable

    override init() {
        super.init()

        locationManager.delegate = self
        locationManager.requestWhenInUseAuthorization()

        locationManager.headingFilter = 1
        locationManager.headingOrientation = .portrait
        locationManager.desiredAccuracy = kCLLocationAccuracyBest

        locationManager.startUpdatingLocation()
        locationManager.startUpdatingHeading()
    }

    func locationManager(_ manager: CLLocationManager, didUpdateHeading newHeading: CLHeading) {
        let raw = newHeading.trueHeading >= 0
            ? newHeading.trueHeading
            : newHeading.magneticHeading

        let smoothed = lowPassAngleFilter(newValue: raw)
        heading = smoothed
    }

    // MARK: - Circular Low-Pass Filter (anti 359° → 0° jump)
    private func lowPassAngleFilter(newValue: Double) -> Double {
        guard let old = filteredHeading else {
            filteredHeading = newValue
            return newValue
        }

        var delta = newValue - old
        if delta > 180 { delta -= 360 }
        if delta < -180 { delta += 360 }

        let absDelta = abs(delta)

        // 🔥 Adaptive alpha
        let adaptiveAlpha: Double
        switch absDelta {
        case 0..<1.5:
            adaptiveAlpha = 0.05   // super stable
        case 1.5..<6:
            adaptiveAlpha = 0.12   // normal movement
        default:
            adaptiveAlpha = 0.28   // fast rotation
        }

        let updated = old + delta * adaptiveAlpha
        let normalized = (updated.truncatingRemainder(dividingBy: 360) + 360)
            .truncatingRemainder(dividingBy: 360)

        filteredHeading = normalized
        return normalized
    }
}
