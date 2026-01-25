import Foundation

// MARK: - Calculation Method

enum CalculationMethod: String, CaseIterable, Identifiable {
    case MWL, ISNA, EGYPT, MAKKAH, KARACHI, TEHRAN, JAFARI
    case FRANCE, RUSSIA, INDONESIA, MALAYSIA, SINGAPORE
    case GULF, KUWAIT, QATAR, TURKEY, DUBAI, TUNISIA, ALGERIA, MOROCCO, PORTUGAL, JORDAN

    var id: String { rawValue }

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
        case .GULF: return "Gulf Region"
        case .KUWAIT: return "Kuwait"
        case .QATAR: return "Qatar"
        case .TURKEY: return "Diyanet İşleri Başkanlığı, Turkey"
        case .DUBAI: return "Dubai"
        case .TUNISIA: return "Tunisia"
        case .ALGERIA: return "Algeria"
        case .MOROCCO: return "Morocco"
        case .PORTUGAL: return "Comunidade Islamica de Lisboa"
        case .JORDAN: return "Ministry of Awqaf, Jordan"
        }
    }
}

// MARK: - Juristic Method

enum JuristicMethod: String, CaseIterable, Identifiable {
    case STANDARD    // Shafi, Maliki, Hanbali
    case HANAFI

    var id: String { rawValue }
}

// MARK: - Parameters

struct CalculationParameters {
    let fajrAngle: Double
    let ishaAngle: Double
    var ishaInterval: Int = 0
    var maghribAngle: Double = 0
    var maghribInterval: Int = 0
    let method: CalculationMethod
}

// MARK: - Calculator

final class PrayerTimeCalculator {

    // Kehati-hatian (iḥtiyāṭ) eksplisit
    private static let SAFETY_OFFSET: [String: Int] = [
        "Fajr": 2,
        "Sunrise": 0,
        "Dhuhr": 1,
        "Asr": 1,
        "Maghrib": 1,
        "Isha": 2
    ]

    // MARK: Parameters per method
    static func getParameters(for method: CalculationMethod) -> CalculationParameters {
        switch method {
        case .MWL:
            return .init(fajrAngle: 18, ishaAngle: 17, method: method)
        case .ISNA:
            return .init(fajrAngle: 15, ishaAngle: 15, method: method)
        case .EGYPT:
            return .init(fajrAngle: 19.5, ishaAngle: 17.5, method: method)
        case .MAKKAH:
            return .init(fajrAngle: 18.5, ishaAngle: 0, ishaInterval: 90, method: method)
        case .KARACHI:
            return .init(fajrAngle: 18, ishaAngle: 18, method: method)
        case .TEHRAN:
            return .init(fajrAngle: 17.7, ishaAngle: 14, maghribAngle: 4.5, method: method)
        case .JAFARI:
            return .init(fajrAngle: 16, ishaAngle: 14, maghribAngle: 4, method: method)
        case .FRANCE:
            return .init(fajrAngle: 12, ishaAngle: 12, method: method)
        case .RUSSIA:
            return .init(fajrAngle: 16, ishaAngle: 15, method: method)
        case .INDONESIA:
            return .init(fajrAngle: 20, ishaAngle: 18, method: method)
        case .MALAYSIA, .SINGAPORE:
            return .init(fajrAngle: 20, ishaAngle: 18, maghribInterval: 2, method: method)
        case .GULF:
            return .init(fajrAngle: 19.5, ishaAngle: 0, ishaInterval: 90, method: method)
        case .KUWAIT:
            return .init(fajrAngle: 18, ishaAngle: 17.5, method: method)
        case .QATAR:
            return .init(fajrAngle: 18, ishaAngle: 0, ishaInterval: 90, method: method)
        case .TURKEY:
            return .init(fajrAngle: 18, ishaAngle: 17, method: method)
        case .DUBAI:
            return .init(fajrAngle: 18.2, ishaAngle: 18.2, method: method)
        case .TUNISIA:
            return .init(fajrAngle: 18, ishaAngle: 18, method: method)
        case .ALGERIA:
            return .init(fajrAngle: 18, ishaAngle: 17, method: method)
        case .MOROCCO:
            return .init(fajrAngle: 19, ishaAngle: 17, method: method)
        case .PORTUGAL:
            // Maghrib 3 min later, Isha 77 min after Maghrib (approx, usually fixed duration after Maghrib)
            // JSON says: "Isha": "77 min". This usually means 77 min after Maghrib? Or fixed time?
            // "params":{"Fajr":18,"Maghrib":"3 min","Isha":"77 min"}
            // Standard implementation for ishaInterval is usually after Maghrib.
            // Let's assume Isha is 77 mins after Maghrib.
            // Wait, ishaInterval in this codebase is usually based on Sunset/Maghrib depending on logic.
            // updateTimes: ishaAngle==0 -> Isha = Maghrib + ishaInterval/60.
            return .init(fajrAngle: 18, ishaAngle: 0, ishaInterval: 77, maghribInterval: 3, method: method)
        case .JORDAN:
            // "params":{"Fajr":18,"Maghrib":"5 min","Isha":18}
            return .init(fajrAngle: 18, ishaAngle: 18, maghribInterval: 5, method: method)
        }
    }

    // MARK: Main API
    static func calculate(
        latitude: Double,
        longitude: Double,
        date: Date,
        timeZone: TimeZone = .current,
        method: CalculationMethod = .MWL,
        juristic: JuristicMethod = .STANDARD
    ) -> [String: String] {

        let params = getParameters(for: method)
        
        print("----- PRAYER TIME DEBUG START -----")
        print("📍 Inputs:")
        print("   Latitude: \(latitude), Longitude: \(longitude)")
        print("   Date: \(date)")
        print("   Method: \(method.rawValue), Juristic: \(juristic.rawValue)")
        print("   Params: FajrAngle=\(params.fajrAngle), IshaAngle=\(params.ishaAngle)")

        // Local date components
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = timeZone

        let year = cal.component(.year, from: date)
        let month = cal.component(.month, from: date)
        let day = cal.component(.day, from: date)

        // UTC midnight for D base
        var utcCal = Calendar(identifier: .gregorian)
        utcCal.timeZone = TimeZone(identifier: "UTC")!

        let utcDate = utcCal.date(from: DateComponents(
            year: year, month: month, day: day
        ))!

        let utcMillis = utcDate.timeIntervalSince1970 * 1000
        let DBase = utcMillis / 86400000 - 10957.5
        
        print("🔢 Intermediate:")
        print("   DBase (Julian Day Offset): \(DBase)")

        // Initial guess
        var times: [String: Double] = [
            "Fajr": 5,
            "Sunrise": 6,
            "Dhuhr": 12,
            "Asr": 13,
            "Sunset": 18,
            "Maghrib": 18,
            "Isha": 18
        ]

        times = processTimes(
            times: times,
            DBase: DBase,
            lat: latitude,
            lng: longitude,
            params: params,
            juristic: juristic
        )

        times = updateTimes(times: times, params: params)
        
        print("⏱ Raw Times (Hours after midnight):")
        print("   \(times)")

        // Formatter
        let tzOffset = Double(timeZone.secondsFromGMT(for: date)) / 3600
        
        print("🌍 Timezone:")
        print("   ID: \(timeZone.identifier)")
        print("   Offset (hours): \(tzOffset)")

        func format(_ hours: Double, name: String) -> String {
            if hours.isNaN { return "00:00" }

            // Apply longitude correction (LMT -> UTC) and then Timezone
            var localHours = hours - (longitude / 15.0) + tzOffset

            while localHours < 0 { localHours += 24 }
            while localHours >= 24 { localHours -= 24 }

            var minutes = Int(round(localHours * 60))
            minutes += SAFETY_OFFSET[name] ?? 0

            let h = (minutes / 60) % 24
            let m = minutes % 60
            return String(format: "%02d:%02d", h, m)
        }

        let result = [
            "Fajr": format(times["Fajr"]!, name: "Fajr"),
            "Sunrise": format(times["Sunrise"]!, name: "Sunrise"),
            "Dhuhr": format(times["Dhuhr"]!, name: "Dhuhr"),
            "Asr": format(times["Asr"]!, name: "Asr"),
            "Maghrib": format(times["Maghrib"]!, name: "Maghrib"),
            "Isha": format(times["Isha"]!, name: "Isha")
        ]
        
        print("🏁 Final Output:")
        print("   \(result)")
        print("----- PRAYER TIME DEBUG END -----")
        
        return result
    }

    // MARK: Core Calculations

    private static func processTimes(
        times: [String: Double],
        DBase: Double,
        lat: Double,
        lng: Double,
        params: CalculationParameters,
        juristic: JuristicMethod
    ) -> [String: Double] {

        func sun(_ t: Double) -> (decl: Double, eqt: Double) {
            sunPosition(DBase: DBase, time: t, lng: lng)
        }

        func midDay(_ t: Double) -> Double {
            fixHour(12 - sun(t).eqt)
        }

        func angleTime(_ angle: Double, _ t: Double, _ dir: Double) -> Double {
            let d = sun(t).decl
            let m = midDay(t)

            let v = (-sin(dtr(angle)) -
                     sin(dtr(lat)) * sin(dtr(d))) /
                    (cos(dtr(lat)) * cos(dtr(d)))

            let h = abs(v) <= 1
                ? rtd(acos(v)) / 15
                : 0

            return m + h * dir
        }

        func asrAngle(_ t: Double) -> Double {
            let factor = juristic == .HANAFI ? 2.0 : 1.0
            let d = sun(t).decl
            return -rtd(atan(1 / (factor + tan(dtr(abs(lat - d))))))
        }

        var t = times
        t["Fajr"] = angleTime(params.fajrAngle, times["Fajr"]!, -1)
        t["Sunrise"] = angleTime(0.833, times["Sunrise"]!, -1)
        t["Dhuhr"] = midDay(times["Dhuhr"]!)
        t["Asr"] = angleTime(asrAngle(times["Asr"]!), times["Asr"]!, 1)
        t["Sunset"] = angleTime(0.833, times["Sunset"]!, 1)

        t["Maghrib"] = params.maghribAngle == 0
            ? t["Sunset"]
            : angleTime(params.maghribAngle, times["Maghrib"]!, 1)

        t["Isha"] = angleTime(params.ishaAngle, times["Isha"]!, 1)
        return t
    }

    private static func updateTimes(
        times: [String: Double],
        params: CalculationParameters
    ) -> [String: Double] {

        var t = times

        if params.maghribInterval > 0 {
            t["Maghrib"] = t["Sunset"]! +
                Double(params.maghribInterval) / 60
        }

        if params.ishaAngle == 0 {
            t["Isha"] = t["Maghrib"]! +
                Double(params.ishaInterval) / 60
        }

        return t
    }

    // MARK: Astronomy

    private static func sunPosition(
        DBase: Double,
        time: Double,
        lng: Double
    ) -> (decl: Double, eqt: Double) {

        let D = DBase + time / 24 - lng / 360

        let g = fixAngle(357.529 + 0.98560028 * D)
        let q = fixAngle(280.459 + 0.98564736 * D)
        let L = fixAngle(q + 1.915 * sin(dtr(g)) + 0.020 * sin(dtr(2 * g)))
        let e = 23.439 - 0.00000036 * D

        let RA = rtd(atan2(cos(dtr(e)) * sin(dtr(L)), cos(dtr(L)))) / 15
        let ra = fixHour(RA)

        let decl = rtd(asin(sin(dtr(e)) * sin(dtr(L))))
        let eqt = q / 15 - ra

        return (decl, eqt)
    }

    // MARK: Math Helpers

    private static func dtr(_ d: Double) -> Double { d * .pi / 180 }
    private static func rtd(_ r: Double) -> Double { r * 180 / .pi }

    private static func fixAngle(_ a: Double) -> Double {
        var a = a - 360 * floor(a / 360)
        if a < 0 { a += 360 }
        return a
    }

    private static func fixHour(_ h: Double) -> Double {
        var h = h - 24 * floor(h / 24)
        if h < 0 { h += 24 }
        return h
    }
}
