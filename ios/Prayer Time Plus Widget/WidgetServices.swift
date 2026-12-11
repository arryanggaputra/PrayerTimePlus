import Foundation
import WidgetKit
import CoreLocation

// MARK: - Models (Independent copies to avoid dependency issues)

struct WidgetPrayerItem: Identifiable, Equatable {
    let id = UUID()
    let name: String
    let timeText: String
}

struct WidgetTimingsResponse: Codable {
    let code: Int
    let status: String
    let data: WidgetTimingData?
}

struct WidgetTimingData: Codable {
    let timings: [String: String]
}

struct WidgetHijriResponse: Codable {
    let code: Int
    let status: String
    let data: WidgetHijriData?
}

struct WidgetHijriData: Codable {
    let hijri: WidgetHijriDateInfo?
}

struct WidgetHijriDateInfo: Codable {
    let date: String?
    let format: String?
    let day: String?
    let month: WidgetHijriMonth?
    let year: String?
    
    var formatted: String? {
        guard let d = day, let m = month?.en, let y = year else { return nil }
        return "\(d) \(m) \(y) AH"
    }
}

struct WidgetHijriMonth: Codable {
    let number: Int
    let en: String
    let ar: String
}

// MARK: - Calculation Logic (Ported from App)

enum CalculationMethod: String, CaseIterable, Identifiable {
    case MWL = "MWL"
    case ISNA = "ISNA"
    case EGYPT = "EGYPT"
    case MAKKAH = "MAKKAH"
    case KARACHI = "KARACHI"
    case TEHRAN = "TEHRAN"
    case JAFARI = "JAFARI"
    case FRANCE = "FRANCE"
    case RUSSIA = "RUSSIA"
    case INDONESIA = "INDONESIA"
    case MALAYSIA = "MALAYSIA"
    case SINGAPORE = "SINGAPORE"
    
    var id: String { self.rawValue }
    
    var displayName: String {
        switch self {
        case .MWL: return "Muslim World League"
        case .ISNA: return "Islamic Society of North America"
        case .EGYPT: return "Egyptian General Authority of Survey"
        case .MAKKAH: return "Umm al-Qura University, Makkah"
        case .KARACHI: return "University of Islamic Sciences, Karachi"
        case .TEHRAN: return "Institute of Geophysics, University of Tehran"
        case .JAFARI: return "Shia Ithna-Ashari, Leva Institute, Qum"
        case .FRANCE: return "Muslims of France"
        case .RUSSIA: return "Spiritual Administration of Muslims of Russia"
        case .INDONESIA: return "Kemenag Indonesia"
        case .MALAYSIA: return "JAKIM Malaysia"
        case .SINGAPORE: return "MUIS Singapore"
        }
    }
}

enum JuristicMethod: String, CaseIterable, Identifiable {
    case STANDARD = "STANDARD" // Shafi, Maliki, Hanbali
    case HANAFI = "HANAFI"
    
    var id: String { self.rawValue }
}

struct CalculationParameters {
    let fajrAngle: Double
    let ishaAngle: Double
    var ishaInterval: Int = 0
    var maghribAngle: Double = 0.0
    var maghribInterval: Int = 0
    let method: CalculationMethod
}

class PrayerTimeCalculator {
    
    static func getParameters(for method: CalculationMethod) -> CalculationParameters {
        switch method {
        case .MWL: return CalculationParameters(fajrAngle: 18.0, ishaAngle: 17.0, method: method)
        case .ISNA: return CalculationParameters(fajrAngle: 15.0, ishaAngle: 15.0, method: method)
        case .EGYPT: return CalculationParameters(fajrAngle: 19.5, ishaAngle: 17.5, method: method)
        case .MAKKAH: return CalculationParameters(fajrAngle: 18.5, ishaAngle: 0.0, ishaInterval: 90, method: method)
        case .KARACHI: return CalculationParameters(fajrAngle: 18.0, ishaAngle: 18.0, method: method)
        case .TEHRAN: return CalculationParameters(fajrAngle: 17.7, ishaAngle: 14.0, maghribAngle: 4.5, method: method)
        case .JAFARI: return CalculationParameters(fajrAngle: 16.0, ishaAngle: 14.0, maghribAngle: 4.0, method: method)
        case .FRANCE: return CalculationParameters(fajrAngle: 12.0, ishaAngle: 12.0, method: method)
        case .RUSSIA: return CalculationParameters(fajrAngle: 16.0, ishaAngle: 15.0, method: method)
        case .INDONESIA: return CalculationParameters(fajrAngle: 20.0, ishaAngle: 18.0, maghribInterval: 2, method: method)
        case .MALAYSIA: return CalculationParameters(fajrAngle: 20.0, ishaAngle: 18.0, maghribInterval: 2, method: method)
        case .SINGAPORE: return CalculationParameters(fajrAngle: 20.0, ishaAngle: 18.0, maghribInterval: 2, method: method)
        }
    }
    
    static func calculate(latitude: Double, longitude: Double, date: Date, method: CalculationMethod = .MWL, juristic: JuristicMethod = .STANDARD) -> [String: String] {
        
        let params = getParameters(for: method)
        var calendar = Calendar(identifier: .gregorian)
        
        // Local components
        calendar.timeZone = TimeZone.current
        let year = calendar.component(.year, from: date)
        let month = calendar.component(.month, from: date) // 1-indexed in Swift
        let day = calendar.component(.day, from: date)
        
        // UTC Time Millis equivalent of local midnight
        var utcCalendar = Calendar(identifier: .gregorian)
        utcCalendar.timeZone = TimeZone(identifier: "UTC")!
        let utcDateComponents = DateComponents(year: year, month: month, day: day, hour: 0, minute: 0, second: 0)
        let utcDate = utcCalendar.date(from: utcDateComponents)!
        let utcTimeMillis = utcDate.timeIntervalSince1970 * 1000.0
        
        // D_base = days since J2000.0
        let DBase = utcTimeMillis / 86400000.0 - 10957.5
        
        // Init times
        var times: [String: Double] = [
            "Fajr": 5.0,
            "Sunrise": 6.0,
            "Dhuhr": 12.0,
            "Asr": 13.0,
            "Sunset": 18.0,
            "Maghrib": 18.0,
            "Isha": 18.0
        ]
        
        let iterations = 1
        for _ in 0..<iterations {
            times = processTimes(times: times, DBase: DBase, lat: latitude, lng: longitude, params: params, juristic: juristic)
        }
        
        times = updateTimes(times: times, params: params)
        
        // Format
        let timezoneOffsetHours = Double(TimeZone.current.secondsFromGMT(for: date)) / 3600.0
        
        func format(_ timeHours: Double) -> String {
            if timeHours.isNaN { return "00:00" }
            
            // 1. Convert to UTC Hours
            let timeUTC = timeHours - longitude / 15.0
            
            // 2. Adjust to Local Time
            var localHours = timeUTC + timezoneOffsetHours
            
            // Normalize
            while localHours < 0 { localHours += 24.0 }
            while localHours >= 24.0 { localHours -= 24.0 }
            
            // Rounding Strategy: CEIL to be safe (prevent praying before time)
            let totalMinutes = Int(ceil(localHours * 60))
            let h = totalMinutes / 60
            let m = totalMinutes % 60
            
            return String(format: "%02d:%02d", h % 24, m)
        }
        
        return [
            "Fajr": format(times["Fajr"] ?? 0),
            "Sunrise": format(times["Sunrise"] ?? 0),
            "Dhuhr": format(times["Dhuhr"] ?? 0),
            "Asr": format(times["Asr"] ?? 0),
            "Maghrib": format(times["Maghrib"] ?? 0),
            "Isha": format(times["Isha"] ?? 0)
        ]
    }
    
    private static func processTimes(times: [String: Double], DBase: Double, lat: Double, lng: Double, params: CalculationParameters, juristic: JuristicMethod) -> [String: Double] {
        
        func getSun(_ t: Double) -> (decl: Double, eqt: Double) {
            return sunPosition(DBase: DBase, time: t, lng: lng)
        }
        
        func getMidDay(_ t: Double) -> Double {
            let eqt = getSun(t).eqt
            return fixHour(12.0 - eqt)
        }
        
        func getAngleTime(angle: Double, t: Double, dir: Double) -> Double {
            let decl = getSun(t).decl
            let mid = getMidDay(t)
            
            let top = -sin(dtr(angle)) - sin(dtr(lat)) * sin(dtr(decl))
            let bottom = cos(dtr(lat)) * cos(dtr(decl))
            let v = top / bottom
            
            let diff = (abs(v) <= 1.0) ? rtd(acos(v)) / 15.0 : 0.0
            return mid + diff * dir
        }
        
        func getAsrAngle(_ t: Double) -> Double {
            let factor = (juristic == .HANAFI) ? 2.0 : 1.0
            let decl = getSun(t).decl
            return -rtd(atan(1.0 / (factor + tan(dtr(abs(lat - decl))))))
        }
        
        var newTimes = times
        newTimes["Fajr"] = getAngleTime(angle: params.fajrAngle, t: times["Fajr"]!, dir: -1)
        newTimes["Sunrise"] = getAngleTime(angle: 0.833, t: times["Sunrise"]!, dir: -1)
        newTimes["Dhuhr"] = getMidDay(times["Dhuhr"]!)
        newTimes["Asr"] = getAngleTime(angle: getAsrAngle(times["Asr"]!), t: times["Asr"]!, dir: 1)
        newTimes["Sunset"] = getAngleTime(angle: 0.833, t: times["Sunset"]!, dir: 1)
        
        if params.maghribAngle == 0.0 {
            newTimes["Maghrib"] = newTimes["Sunset"]
        } else {
            newTimes["Maghrib"] = getAngleTime(angle: params.maghribAngle, t: times["Maghrib"]!, dir: 1)
        }
        
        newTimes["Isha"] = getAngleTime(angle: params.ishaAngle, t: times["Isha"]!, dir: 1)
        
        return newTimes
    }
    
    private static func updateTimes(times: [String: Double], params: CalculationParameters) -> [String: Double] {
        var updated = times
        
        // Maghrib
        // If angle is used, it's already in 'updated' from process.
        // If interval is used (and angle might be 0 or small for defaults), we add to Sunset.
        // For simplicity matching Android:
        if params.maghribInterval != 0 {
            if let sunset = updated["Sunset"] {
                updated["Maghrib"] = sunset + Double(params.maghribInterval) / 60.0
            }
        }
        
        // Isha
        if params.ishaAngle == 0.0 {
            if let maghrib = updated["Maghrib"] {
                updated["Isha"] = maghrib + Double(params.ishaInterval) / 60.0
            }
        }
        
        return updated
    }
    
    // MARK: - Astronomical Formulas
    
    private static func sunPosition(DBase: Double, time: Double, lng: Double) -> (decl: Double, eqt: Double) {
        // JS: const D = this.utcTime / 864e5 - 10957.5 + this.value(time) / 24 - lng / 360;
        let D = DBase + time / 24.0 - lng / 360.0
        
        let g = fixAngle(357.529 + 0.98560028 * D)
        let q = fixAngle(280.459 + 0.98564736 * D)
        let L = fixAngle(q + 1.915 * sin(dtr(g)) + 0.020 * sin(dtr(2 * g)))
        let e = 23.439 - 0.00000036 * D
        
        let RA = rtd(atan2(cos(dtr(e)) * sin(dtr(L)), cos(dtr(L)))) / 15.0
        let ra = fixHour(RA)
        
        let decl = rtd(asin(sin(dtr(e)) * sin(dtr(L))))
        let eqt = q / 15.0 - ra
        
        return (decl, eqt)
    }
    
    private static func dtr(_ d: Double) -> Double { return d * .pi / 180.0 }
    private static func rtd(_ r: Double) -> Double { return r * 180.0 / .pi }
    
    private static func fixAngle(_ a: Double) -> Double {
        var angle = a - 360.0 * floor(a / 360.0)
        if angle < 0 { angle += 360.0 }
        return angle
    }
    
    private static func fixHour(_ h: Double) -> Double {
         var hour = h - 24.0 * floor(h / 24.0)
         if hour < 0 { hour += 24.0 }
         return hour
    }
}

// MARK: - Location Refresh

/// Lets the widget pick up a new GPS location on its own, without the main app
/// being opened. Needs NSWidgetWantsLocation in the widget's Info.plist and the
/// user to have granted location access to the app.
@MainActor
final class WidgetLocationRefresher: NSObject, CLLocationManagerDelegate {
    private let manager = CLLocationManager()
    private var continuation: CheckedContinuation<CLLocation?, Never>?
    private let defaults: UserDefaults

    /// Re-geocode and save only when the device moved this far from the stored point.
    private let minDistanceMeters: CLLocationDistance = 1000
    /// A cached fix younger than this is good enough; skip a fresh request.
    private let maxCachedAge: TimeInterval = 15 * 60
    private let requestTimeout: UInt64 = 10 * 1_000_000_000

    init(defaults: UserDefaults) {
        self.defaults = defaults
        super.init()
        manager.delegate = self
        manager.desiredAccuracy = kCLLocationAccuracyKilometer
    }

    /// Updates the shared location if GPS mode is on and the device has moved.
    func refreshIfNeeded() async {
        guard defaults.bool(forKey: "use_gps") else { return }
        guard manager.isAuthorizedForWidgetUpdates else { return }
        guard let location = await currentLocation() else { return }

        let storedLat = defaults.double(forKey: "latitude")
        let storedLon = defaults.double(forKey: "longitude")
        if storedLat != 0 || storedLon != 0 {
            let stored = CLLocation(latitude: storedLat, longitude: storedLon)
            if location.distance(from: stored) < minDistanceMeters { return }
        }

        var city: String?
        var country: String?
        var timeZoneId = TimeZone.current.identifier
        if let place = try? await CLGeocoder().reverseGeocodeLocation(location).first {
            city = place.locality ?? place.subAdministrativeArea
            country = place.country
            if let tz = place.timeZone { timeZoneId = tz.identifier }
        }

        defaults.set(location.coordinate.latitude, forKey: "latitude")
        defaults.set(location.coordinate.longitude, forKey: "longitude")
        defaults.set(timeZoneId, forKey: "timezone_id")
        if let city = city, !city.isEmpty { defaults.set(city, forKey: "city") }
        if let country = country, !country.isEmpty { defaults.set(country, forKey: "country") }
    }

    private func currentLocation() async -> CLLocation? {
        if let cached = manager.location, -cached.timestamp.timeIntervalSinceNow < maxCachedAge {
            return cached
        }
        return await withCheckedContinuation { cont in
            continuation = cont
            manager.requestLocation()
            Task { [weak self] in
                try? await Task.sleep(nanoseconds: self?.requestTimeout ?? 0)
                self?.finish(with: self?.manager.location)
            }
        }
    }

    private func finish(with location: CLLocation?) {
        guard let cont = continuation else { return }
        continuation = nil
        cont.resume(returning: location)
    }

    nonisolated func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        let last = locations.last
        Task { @MainActor in self.finish(with: last) }
    }

    nonisolated func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        print("Widget location failed: \(error.localizedDescription)")
        Task { @MainActor in self.finish(with: nil) }
    }
}

// MARK: - Service

class WidgetAPIService {
    enum APIError: Error {
        case invalidURL
        case networkError(Error)
        case decodingError(Error)
        case apiError(Int)
        case noData
    }
    
    private let baseURL = "https://api.aladhan.com/v1"
    private let suiteName = "group.com.prayertimeplus.shared"
    
    private var sharedDefaults: UserDefaults {
        return UserDefaults(suiteName: suiteName) ?? .standard
    }

    func refreshLocationIfNeeded() async {
        let refresher = await WidgetLocationRefresher(defaults: sharedDefaults)
        await refresher.refreshIfNeeded()
    }
    
    func getLocationInfo() -> (city: String, lat: Double, lon: Double) {
        let city = sharedDefaults.string(forKey: "city") ?? "Jakarta"
        let lat = sharedDefaults.double(forKey: "latitude")
        let lon = sharedDefaults.double(forKey: "longitude")
        
        if lat == 0.0 && lon == 0.0 {
            return (city, -6.2088, 106.8456)
        }
        return (city, lat, lon)
    }
    
    func fetchTimings() async throws -> [WidgetPrayerItem] {
        let (_, lat, lon) = getLocationInfo()
        
        // Load Calculation Method from Preferences
        let methodStr = sharedDefaults.string(forKey: "calc_method") ?? "MWL"
        let juristicStr = sharedDefaults.string(forKey: "juristic_method") ?? "STANDARD"
        
        let method = CalculationMethod(rawValue: methodStr) ?? .MWL
        let juristic = JuristicMethod(rawValue: juristicStr) ?? .STANDARD
        
        // Calculate Locally (Sync)
        let rawMap = PrayerTimeCalculator.calculate(
            latitude: lat,
            longitude: lon,
            date: Date(),
            method: method,
            juristic: juristic
        )
        
        let order = ["Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"]
        let rawPrayers = order.compactMap { name -> WidgetPrayerItem? in
            guard let time = rawMap[name] else { return nil }
            return WidgetPrayerItem(name: name, timeText: time)
        }
        
        // Apply Corrections
        return applyCorrections(to: rawPrayers)
    }
    
    // MARK: - Correction Logic
    
    private func getCorrection(for prayer: String) -> Int {
        let key = "offset_\(prayer)"
        return sharedDefaults.integer(forKey: key)
    }
    
    private func applyCorrections(to prayers: [WidgetPrayerItem]) -> [WidgetPrayerItem] {
        return prayers.map { item in
            let offset = getCorrection(for: item.name)
            if offset == 0 { return item }
            
            // Parse time
            let parts = item.timeText.split(separator: ":")
            guard parts.count >= 2,
                  let h = Int(parts[0]),
                  let m = Int(parts[1]) else { return item }
            
            // Apply offset
            var totalMinutes = h * 60 + m + offset
            
            // Normalize
            if totalMinutes < 0 { totalMinutes += 24 * 60 }
            if totalMinutes >= 24 * 60 { totalMinutes -= 24 * 60 }
            
            let newH = totalMinutes / 60
            let newM = totalMinutes % 60
            
            let newTimeText = String(format: "%02d:%02d", newH, newM)
            return WidgetPrayerItem(name: item.name, timeText: newTimeText)
        }
    }
    
    func fetchHijriDate() async throws -> String? {
        // Fetch Hijri from API because calculation is complex and not ported
        let date = Date()
        let formatter = DateFormatter()
        formatter.dateFormat = "dd-MM-yyyy"
        let dateStr = formatter.string(from: date)
        
        let urlString = "\(baseURL)/gToH/\(dateStr)"
        guard let url = URL(string: urlString) else { throw APIError.invalidURL }
        
        let (data, response) = try await URLSession.shared.data(from: url)
        
        if let httpResponse = response as? HTTPURLResponse, httpResponse.statusCode != 200 {
            throw APIError.apiError(httpResponse.statusCode)
        }
        
        let decoder = JSONDecoder()
        let result = try decoder.decode(WidgetHijriResponse.self, from: data)
        
        return result.data?.hijri?.formatted
    }
}
