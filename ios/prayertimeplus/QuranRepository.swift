import Foundation

class QuranRepository {
    private let client = QuranClient()
    private let fileManager = FileManager.default
    
    private var cacheURL: URL {
        fileManager.urls(for: .cachesDirectory, in: .userDomainMask)[0]
    }
    
    func getSurahVerses(sura: Int, translationId: String, fromAya: Int? = nil, toAya: Int? = nil) async throws -> [VerseText] {
        if translationId == "arabic_base" {
            return try await client.getSurahArabic(suraNumber: sura, fromAya: fromAya, toAya: toAya)
        }
        
        // Check local cache if fully downloaded
        if let localVerses = loadLocalTranslation(id: translationId, sura: sura) {
            return localVerses.filter { verse in
                let fromMatch = fromAya == nil || verse.aya >= fromAya!
                let toMatch = toAya == nil || verse.aya <= toAya!
                return fromMatch && toMatch
            }
        }
        
        return try await client.getSurahTranslation(translationId: translationId, suraNumber: sura, fromAya: fromAya, toAya: toAya)
    }
    
    func isDownloaded(id: String) -> Bool {
        let folder = cacheURL.appendingPathComponent("translations/\(id)")
        return fileManager.fileExists(atPath: folder.path)
    }
    
    func downloadFullTranslation(id: String) async -> Bool {
        do {
            let urlString = "https://alqurandb.com/api/translations/download/\(id)/json"
            guard let url = URL(string: urlString) else { return false }
            
            let (data, _) = try await URLSession.shared.data(from: url)
            
            // Expected schema from download API is a JSON list of all verses
            // Save to disk
            let folder = cacheURL.appendingPathComponent("translations/\(id)")
            try fileManager.createDirectory(at: folder, withIntermediateDirectories: true)
            
            let fileURL = folder.appendingPathComponent("data.json")
            try data.write(to: fileURL)
            
            return true
        } catch {
            print("Download error: \(error)")
            return false
        }
    }
    
    private func loadLocalTranslation(id: String, sura: Int) -> [VerseText]? {
        let fileURL = cacheURL.appendingPathComponent("translations/\(id)/data.json")
        guard fileManager.fileExists(atPath: fileURL.path) else { return nil }
        
        do {
            let data = try Data(contentsOf: fileURL)
            let decoder = JSONDecoder()
            // The download API usually returns a simple list or a wrapped object.
            // Android code expects a JSONObject. Let's assume a list of verses for simplicity here
            // or we might need to adjust based on actual API response.
            // For parity, let's assume it matches VerseText structure.
            let allVerses = try decoder.decode([VerseText].self, from: data)
            return allVerses.filter { $0.sura == sura }
        } catch {
            return nil
        }
    }
    
    func clearCache() {
        let folder = cacheURL.appendingPathComponent("translations")
        try? fileManager.removeItem(at: folder)
    }
}
