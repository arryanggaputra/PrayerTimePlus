import Foundation
import Combine

class QuranViewModel: ObservableObject {
    private let repository = QuranRepository()
    private let client = QuranClient()
    
    @Published var translations: [TranslationItem] = []
    @Published var currentVersesMap: [Int: [VerseText]] = [:]
    @Published var selectedTranslationIds: [String] = []
    @Published var lastReadSurah: Int? = nil
    @Published var isLoading: Bool = false
    @Published var errorMessage: String? = nil
    @Published var bookmarks: [String] = []
    @Published var showTranslation: Bool = true
    @Published var arabicFontSize: CGFloat = 28
    @Published var arabicFont: String = "uthmanic"
    @Published var surahList: [SurahMetadata] = []
    @Published var downloadProgress: Double? = nil
    @Published var downloadingIds: Set<String> = []
    
    private var currentSura: Int? = nil
    
    init() {
        self.loadPreferences()
        self.loadTranslations()
    }
    
    func loadPreferences() {
        // Simple mock of Android's PrayerPreferences
        let defaults = UserDefaults.standard
        self.selectedTranslationIds = defaults.stringArray(forKey: "quran_selected_translations") ?? []
        self.lastReadSurah = defaults.integer(forKey: "quran_last_read_surah")
        if self.lastReadSurah == 0 { self.lastReadSurah = nil }
        self.bookmarks = defaults.stringArray(forKey: "quran_bookmarks") ?? []
        self.showTranslation = defaults.object(forKey: "quran_show_translation") as? Bool ?? true
        self.arabicFontSize = CGFloat(defaults.integer(forKey: "quran_font_size"))
        if self.arabicFontSize == 0 { self.arabicFontSize = 28 }
        self.arabicFont = defaults.string(forKey: "quran_arabic_font") ?? "uthmanic"
    }
    
    func savePreferences() {
        let defaults = UserDefaults.standard
        defaults.set(selectedTranslationIds, forKey: "quran_selected_translations")
        if let last = lastReadSurah { defaults.set(last, forKey: "quran_last_read_surah") }
        defaults.set(bookmarks, forKey: "quran_bookmarks")
        defaults.set(showTranslation, forKey: "quran_show_translation")
        defaults.set(Int(arabicFontSize), forKey: "quran_font_size")
        defaults.set(arabicFont, forKey: "quran_arabic_font")
    }
    
    func loadTranslations() {
        Task {
            @MainActor in
            do {
                let list = try await client.getTranslations()
                self.translations = list.map { item in
                    var newItem = item
                    newItem.isDownloaded = repository.isDownloaded(id: item.id)
                    return newItem
                }
                
                if self.selectedTranslationIds.isEmpty && !list.isEmpty {
                    self.selectedTranslationIds = [list.first!.id]
                }
                updateLocalizedSurahList()
            } catch {
                self.errorMessage = "Failed to load translations list."
            }
        }
    }
    
    func updateLocalizedSurahList() {
        let primaryId = selectedTranslationIds.last ?? ""
        let targetLang = translations.first(where: { $0.id == primaryId })?.language ?? "english"
        
        let langCode: String = {
            switch targetLang.lowercased() {
            case "indonesian": return "id"
            case "japanese": return "ja"
            case "turkish": return "tr"
            case "urdu": return "ur"
            case "bengali": return "bn"
            case "french": return "fr"
            case "spanish": return "es"
            case "german": return "de"
            case "russian": return "ru"
            case "hindi": return "hi"
            case "malay": return "ms"
            case "korean": return "ko"
            case "chinese": return "zh"
            case "italian": return "it"
            case "dutch": return "nl"
            case "portuguese": return "pt"
            case "thai": return "th"
            case "vietnamese": return "vi"
            default: return "en"
            }
        }()
        
        Task {
            @MainActor in
            do {
                let chapters = try await client.getChapters(languageCode: langCode)
                if !chapters.isEmpty {
                    self.surahList = chapters.map { ch in
                        SurahMetadata(
                            id: ch.id,
                            number: ch.id,
                            name: ch.nameSmall,
                            meaning: ch.translatedName,
                            verseCount: ch.versesCount,
                            type: ch.revelationPlace == "makkah" ? "Meccan" : "Medinan",
                            arabicName: ch.nameArabic
                        )
                    }
                }
            } catch {
                print("Failed to load localized surah list: \(error)")
            }
        }
    }
    
    func toggleTranslation(_ id: String) {
        if selectedTranslationIds.contains(id) {
            if selectedTranslationIds.count > 1 {
                selectedTranslationIds.removeAll(where: { $0 == id })
            }
        } else {
            selectedTranslationIds.append(id)
        }
        savePreferences()
        updateLocalizedSurahList()
        if let current = currentSura {
            loadSurah(current)
        }
    }
    
    func loadSurah(_ sura: Int, fromAya: Int? = nil, toAya: Int? = nil) {
        self.currentSura = sura
        self.lastReadSurah = sura
        savePreferences()
        
        Task {
            @MainActor in
            self.isLoading = true
            self.errorMessage = nil
            do {
                var newMap: [Int: [VerseText]] = [:]
                // Always add Arabic base
                let arabicVerses = try await repository.getSurahVerses(sura: sura, translationId: "arabic_base", fromAya: fromAya, toAya: toAya)
                for v in arabicVerses {
                    newMap[v.aya, default: []].append(v)
                }
                
                for id in selectedTranslationIds {
                    let verses = try await repository.getSurahVerses(sura: sura, translationId: id, fromAya: fromAya, toAya: toAya)
                    for v in verses {
                        newMap[v.aya, default: []].append(v)
                    }
                }
                
                self.currentVersesMap = newMap
                if newMap.isEmpty {
                    self.errorMessage = "Failed to load Surah \(sura). Verify internet connection."
                }
            } catch {
                self.errorMessage = error.localizedDescription
            }
            self.isLoading = false
        }
    }
    
    func toggleBookmark(surah: Int, aya: Int, surahName: String) {
        let entryPrefix = "\(surah):\(aya):"
        if let index = bookmarks.firstIndex(where: { $0.hasPrefix(entryPrefix) }) {
            bookmarks.remove(at: index)
        } else {
            bookmarks.append("\(surah):\(aya):\(surahName)")
        }
        savePreferences()
    }
    
    func downloadTranslation(_ id: String) {
        guard !downloadingIds.contains(id) else { return }
        
        Task {
            @MainActor in
            downloadingIds.insert(id)
            let success = await repository.downloadFullTranslation(id: id)
            downloadingIds.remove(id)
            if success {
                loadTranslations() // Refresh list to update isDownloaded
            }
        }
    }
    
    func clearCache() {
        repository.clearCache()
        loadTranslations()
    }
}
