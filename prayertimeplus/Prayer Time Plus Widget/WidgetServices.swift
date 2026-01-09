import Foundation
import WidgetKit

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
        
        let urlString = "\(baseURL)/timings?latitude=\(lat)&longitude=\(lon)&method=2"
        guard let url = URL(string: urlString) else { throw APIError.invalidURL }
        
        let (data, response) = try await URLSession.shared.data(from: url)
        
        if let httpResponse = response as? HTTPURLResponse, httpResponse.statusCode != 200 {
            throw APIError.apiError(httpResponse.statusCode)
        }
        
        let decoder = JSONDecoder()
        let result = try decoder.decode(WidgetTimingsResponse.self, from: data)
        
        guard let timings = result.data?.timings else { throw APIError.noData }
        
        let order = ["Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"]
        let rawPrayers = order.compactMap { name -> WidgetPrayerItem? in
            guard let time = timings[name] else { return nil }
            return WidgetPrayerItem(name: name, timeText: String(time.prefix(5)))
        }
        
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
