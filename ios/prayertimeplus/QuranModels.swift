import Foundation

struct TranslationItem: Codable, Identifiable, Equatable {
    let id: String
    let language: String
    let name: String
    let translator: String
    let name_in_language: String?
    let source: String?
    var isDownloaded: Bool = false
    
    enum CodingKeys: String, CodingKey {
        case id, language, translator, source
        case name_in_language
    }
    
    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        language = try container.decode(String.self, forKey: .language)
        translator = try container.decode(String.self, forKey: .translator)
        source = try container.decodeIfPresent(String.self, forKey: .source)
        name_in_language = try container.decodeIfPresent(String.self, forKey: .name_in_language)
        name = name_in_language ?? translator
        isDownloaded = false
    }
}

struct TranslationResponse: Codable {
    let total: Int
    let translations: [TranslationItem]
}

struct VerseText: Codable {
    let sura: Int
    let aya: Int
    let text: String
    let footnotes: String?
}

struct SurahResponse: Codable {
    let sura: Int
    let total: Int
    let verses: [VerseText]
}

struct ChapterItem: Codable, Identifiable {
    let id: Int
    let nameSmall: String
    let nameArabic: String
    let versesCount: Int
    let revelationPlace: String
    let translatedName: String
    
    enum CodingKeys: String, CodingKey {
        case id
        case nameSmall = "name_simple"
        case nameArabic = "name_arabic"
        case versesCount = "verses_count"
        case revelationPlace = "revelation_place"
        case translatedNameWrapper = "translated_name"
    }
    
    struct TranslatedName: Codable {
        let name: String
    }
    
    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(Int.self, forKey: .id)
        nameSmall = try container.decode(String.self, forKey: .nameSmall)
        nameArabic = try container.decode(String.self, forKey: .nameArabic)
        versesCount = try container.decode(Int.self, forKey: .versesCount)
        revelationPlace = try container.decode(String.self, forKey: .revelationPlace)
        let wrapper = try container.decode(TranslatedName.self, forKey: .translatedNameWrapper)
        translatedName = wrapper.name
    }
    // Add Encodable conformance
    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(id, forKey: .id)
        try container.encode(nameSmall, forKey: .nameSmall)
        try container.encode(nameArabic, forKey: .nameArabic)
        try container.encode(versesCount, forKey: .versesCount)
        try container.encode(revelationPlace, forKey: .revelationPlace)
        try container.encode(TranslatedName(name: translatedName), forKey: .translatedNameWrapper)
    }
}

struct ChapterResponse: Codable {
    let chapters: [ChapterItem]
}

struct SurahMetadata: Identifiable, Equatable {
    let id: Int // Same as number
    let number: Int
    let name: String
    let meaning: String
    let verseCount: Int
    let type: String
    let arabicName: String
}
