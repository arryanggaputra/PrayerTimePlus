import Foundation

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
    var adjustments: [String: Int] = [:]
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
        case .INDONESIA: return CalculationParameters(fajrAngle: 20.0, ishaAngle: 18.0, method: method, adjustments: ["Fajr": 2, "Sunrise": 2, "Dhuhr": 2, "Asr": 2, "Maghrib": 2, "Isha": 2])
        case .MALAYSIA: return CalculationParameters(fajrAngle: 20.0, ishaAngle: 18.0, maghribInterval: 2, method: method)
        case .SINGAPORE: return CalculationParameters(fajrAngle: 20.0, ishaAngle: 18.0, maghribInterval: 2, method: method)
        }
    }
    
    static func calculate(latitude: Double, longitude: Double, date: Date, method: CalculationMethod = .MWL, juristic: JuristicMethod = .STANDARD) -> [String: String] {
        
        let params = getParameters(for: method)
        var calendar = Calendar(identifier: .gregorian)
        // Ensure we usage the calendar with strict UTC checks for base D calc
        // JS: using local year, month, day components as if they were UTC for D base calculation
        
        // Local components
        calendar.timeZone = TimeZone.current
        let year = calendar.component(.year, from: date)
        let month = calendar.component(.month, from: date) // 1-indexed in Swift
        let day = calendar.component(.day, from: date)
        
        // UTC Time Millis equivalent of local midnight
        // JS: Date.UTC(year, month-1, day) -> milliseconds
        var utcCalendar = Calendar(identifier: .gregorian)
        utcCalendar.timeZone = TimeZone(identifier: "UTC")!
        let utcDateComponents = DateComponents(year: year, month: month, day: day, hour: 0, minute: 0, second: 0)
        let utcDate = utcCalendar.date(from: utcDateComponents)!
        let utcTimeMillis = utcDate.timeIntervalSince1970 * 1000.0
        
        // D_base = days since J2000.0
        // JS: utcTime/864e5 - 10957.5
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
            "Fajr": format((times["Fajr"] ?? 0) + Double(params.adjustments["Fajr"] ?? 0) / 60.0),
            "Sunrise": format((times["Sunrise"] ?? 0) + Double(params.adjustments["Sunrise"] ?? 0) / 60.0),
            "Dhuhr": format((times["Dhuhr"] ?? 0) + Double(params.adjustments["Dhuhr"] ?? 0) / 60.0),
            "Asr": format((times["Asr"] ?? 0) + Double(params.adjustments["Asr"] ?? 0) / 60.0),
            "Maghrib": format((times["Maghrib"] ?? 0) + Double(params.adjustments["Maghrib"] ?? 0) / 60.0),
            "Isha": format((times["Isha"] ?? 0) + Double(params.adjustments["Isha"] ?? 0) / 60.0)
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
    
    // Not needed: julianDate
    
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
    
    // Not needed: computeTime / computeMidDay / computeAsr (moved to processTimes closures or helpers inside)
    
    // MARK: - Helpers
    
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
