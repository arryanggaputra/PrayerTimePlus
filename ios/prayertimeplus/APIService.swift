import Foundation

class APIService {
    enum APIError: Error {
        case invalidURL
        case networkError(Error)
        case decodingError(Error)
        case apiError(Int)
        case noData
    }
    
    private let baseURL = "https://api.aladhan.com/v1"
    
    func fetchTimings(latitude: Double, longitude: Double) async throws -> [PrayerItem] {
        let urlString = "\(baseURL)/timings?latitude=\(latitude)&longitude=\(longitude)&method=2"
        guard let url = URL(string: urlString) else { throw APIError.invalidURL }
        
        let (data, response) = try await URLSession.shared.data(from: url)
        
        if let httpResponse = response as? HTTPURLResponse, httpResponse.statusCode != 200 {
            throw APIError.apiError(httpResponse.statusCode)
        }
        
        let decoder = JSONDecoder()
        let result = try decoder.decode(TimingsResponse.self, from: data)
        
        guard let timings = result.data?.timings else { throw APIError.noData }
        
        let order = ["Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"]
        return order.compactMap { name in
            guard let time = timings[name] else { return nil }
            return PrayerItem(name: name, timeText: String(time.prefix(5)))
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
        let result = try decoder.decode(HijriResponse.self, from: data)
        
        return result.data?.hijri?.formatted
    }
}
