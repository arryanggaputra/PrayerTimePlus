import Foundation
import CoreLocation

class PrayerPreferences {
    private static let keyCity = "city"
    private static let keyCountry = "country"
    private static let keyLatitude = "latitude"
    private static let keyLongitude = "longitude"
    private static let keyUseGps = "use_gps"
    
    private static let suiteName = "group.com.prayertimeplus.shared"
    
    private static var sharedDefaults: UserDefaults {
        return UserDefaults(suiteName: suiteName) ?? .standard
    }
    
    static func saveLocation(city: String, country: String) {
        sharedDefaults.set(city, forKey: keyCity)
        sharedDefaults.set(country, forKey: keyCountry)
        sharedDefaults.set(false, forKey: keyUseGps)
    }
    
    static func saveGpsLocation(latitude: Double, longitude: Double, city: String, country: String) {
        sharedDefaults.set(latitude, forKey: keyLatitude)
        sharedDefaults.set(longitude, forKey: keyLongitude)
        sharedDefaults.set(city, forKey: keyCity)
        sharedDefaults.set(country, forKey: keyCountry)
        sharedDefaults.set(true, forKey: keyUseGps)
    }
    
    static func getCity() -> String {
        return sharedDefaults.string(forKey: keyCity) ?? "Jakarta"
    }
    
    static func getCountry() -> String {
        return sharedDefaults.string(forKey: keyCountry) ?? "Indonesia"
    }
    
    static func getLocation() -> (Double, Double) {
        let lat = sharedDefaults.double(forKey: keyLatitude)
        let lon = sharedDefaults.double(forKey: keyLongitude)
        
        // Default to Jakarta if 0.0
        if lat == 0.0 && lon == 0.0 {
            return (-6.2088, 106.8456)
        }
        return (lat, lon)
    }
    
    static func useGps() -> Bool {
        return sharedDefaults.bool(forKey: keyUseGps)
    }
    
    // MARK: - Corrections
    static func saveCorrection(for prayer: String, minutes: Int) {
        let key = "offset_\(prayer)"
        sharedDefaults.set(minutes, forKey: key)
    }
    
    static func getCorrection(for prayer: String) -> Int {
        let key = "offset_\(prayer)"
        return sharedDefaults.integer(forKey: key)
    }
    
    // MARK: - Notifications
    static func saveNotificationEnabled(for prayer: String, enabled: Bool) {
        let key = "notify_\(prayer)"
        sharedDefaults.set(enabled, forKey: key)
    }
    
    static func getNotificationEnabled(for prayer: String) -> Bool {
        let key = "notify_\(prayer)"
        // Default to true if not set
        if sharedDefaults.object(forKey: key) == nil {
            return true
        }
        return sharedDefaults.bool(forKey: key)
    }
    
    // MARK: - Adzan Sound
    static func saveAdzanSoundEnabled(_ enabled: Bool) {
        let key = "adzan_sound_enabled"
        sharedDefaults.set(enabled, forKey: key)
    }
    
    static func isAdzanSoundEnabled() -> Bool {
        let key = "adzan_sound_enabled"
        // Default to true as per user request
        if sharedDefaults.object(forKey: key) == nil {
            return true
        }
        return sharedDefaults.bool(forKey: key)
    }
    
    // MARK: - Calculation Methods
    static func saveCalculationMethod(_ method: String) {
        sharedDefaults.set(method, forKey: "calc_method")
    }
    
    static func getCalculationMethod() -> String {
        return sharedDefaults.string(forKey: "calc_method") ?? "MWL"
    }
    
    static func saveJuristicMethod(_ method: String) {
        sharedDefaults.set(method, forKey: "juristic_method")
    }
    
    static func getJuristicMethod() -> String {
        return sharedDefaults.string(forKey: "juristic_method") ?? "STANDARD"
    }
}
