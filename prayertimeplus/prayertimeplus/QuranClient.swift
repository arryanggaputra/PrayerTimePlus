import Foundation

class QuranClient {
    private let alQuranBaseURL = "https://alqurandb.com"
    private let quranComBaseURL = "https://api.quran.com/api/v4"
    
    enum ClientError: Error {
        case invalidURL
        case networkError(Error)
        case decodingError(Error)
        case apiError(Int)
        case noData
    }
    
    func getTranslations() async throws -> [TranslationItem] {
        let urlString = "\(alQuranBaseURL)/api/translations"
        guard let url = URL(string: urlString) else { throw ClientError.invalidURL }
        
        let (data, response) = try await URLSession.shared.data(from: url)
        
        if let httpResponse = response as? HTTPURLResponse, httpResponse.statusCode != 200 {
            throw ClientError.apiError(httpResponse.statusCode)
        }
        
        let decoder = JSONDecoder()
        let result = try decoder.decode(TranslationResponse.self, from: data)
        return result.translations
    }
    
    func getSurahArabic(suraNumber: Int, fromAya: Int? = nil, toAya: Int? = null) async throws -> [VerseText] {
        var urlString = "\(alQuranBaseURL)/api/quran/\(suraNumber)"
        var components = URLComponents(string: urlString)
        var queryItems: [URLQueryItem] = []
        if let from = fromAya { queryItems.append(URLQueryItem(name: "from_aya", value: "\(from)")) }
        if let to = toAya { queryItems.append(URLQueryItem(name: "to_aya", value: "\(to)")) }
        components?.queryItems = queryItems
        
        guard let url = components?.url else { throw ClientError.invalidURL }
        
        let (data, response) = try await URLSession.shared.data(from: url)
        
        if let httpResponse = response as? HTTPURLResponse, httpResponse.statusCode != 200 {
            throw ClientError.apiError(httpResponse.statusCode)
        }
        
        let decoder = JSONDecoder()
        let result = try decoder.decode(SurahResponse.self, from: data)
        return result.verses
    }
    
    func getSurahTranslation(translationId: String, suraNumber: Int, fromAya: Int? = nil, toAya: Int? = null) async throws -> [VerseText] {
        let urlString = "\(alQuranBaseURL)/api/translations/\(translationId)/\(suraNumber)"
        var components = URLComponents(string: urlString)
        var queryItems: [URLQueryItem] = []
        if let from = fromAya { queryItems.append(URLQueryItem(name: "from_aya", value: "\(from)")) }
        if let to = toAya { queryItems.append(URLQueryItem(name: "to_aya", value: "\(to)")) }
        components?.queryItems = queryItems
        
        guard let url = components?.url else { throw ClientError.invalidURL }
        
        let (data, response) = try await URLSession.shared.data(from: url)
        
        if let httpResponse = response as? HTTPURLResponse, httpResponse.statusCode != 200 {
            throw ClientError.apiError(httpResponse.statusCode)
        }
        
        let decoder = JSONDecoder()
        let result = try decoder.decode(SurahResponse.self, from: data)
        return result.verses
    }
    
    func getChapters(languageCode: String) async throws -> [ChapterItem] {
        let urlString = "\(quranComBaseURL)/chapters?language=\(languageCode)"
        guard let url = URL(string: urlString) else { throw ClientError.invalidURL }
        
        let (data, response) = try await URLSession.shared.data(from: url)
        
        if let httpResponse = response as? HTTPURLResponse, httpResponse.statusCode != 200 {
            throw ClientError.apiError(httpResponse.statusCode)
        }
        
        let decoder = JSONDecoder()
        let result = try decoder.decode(ChapterResponse.self, from: data)
        return result.chapters
    }
}
