import Foundation

// UI Model
struct PrayerItem: Identifiable, Equatable {
    let id = UUID()
    let name: String
    let timeText: String
}

// API Models
struct TimingsResponse: Codable {
    let code: Int
    let status: String
    let data: TimingData?
}

struct TimingData: Codable {
    let timings: [String: String]
}

struct HijriResponse: Codable {
    let code: Int
    let status: String
    let data: HijriData?
}

struct HijriData: Codable {
    let hijri: HijriDateInfo?
}

struct HijriDateInfo: Codable {
    let date: String?
    let format: String?
    let day: String?
    let month: HijriMonth?
    let year: String?
    
    var formatted: String? {
        guard let d = day, let m = month?.en, let y = year else { return nil }
        return "\(d) \(m) \(y) AH"
    }
}

struct HijriMonth: Codable {
    let number: Int
    let en: String
    let ar: String
}
