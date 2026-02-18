import SwiftUI

struct VerseRow: View {
    let aya: Int
    let verses: [VerseText]
    @ObservedObject var viewModel: QuranViewModel
    let onAction: () -> Void
    
    var body: some View {
        VStack(alignment: .trailing, spacing: 12) {
            // Arabic Text
            if let arabic = verses.first(where: { $0.sura != 0 }) { // Simplified check for Arabic
                 // In practice, we know which one is Arabic from the map logic in ViewModel
            }
            
            // For simplicity, we assume first in list for Arabic if grouped correctly
            let arabicVerse = verses[0]
            
            HStack(alignment: .top) {
                // Aya Badge
                ZStack {
                    Circle()
                        .stroke(Color.greenPrimary.opacity(0.3), lineWidth: 1)
                        .frame(width: 32, height: 32)
                    
                    Text("\(aya)")
                        .font(.caption2)
                        .scaleEffect(0.8)
                }
                .padding(.top, 4)
                
                Spacer()
                
                Text(arabicVerse.text)
                    .font(.custom(viewModel.arabicFont == "uthmanic" ? "UthmanicHafsV22" : "IndoPak", size: viewModel.arabicFontSize))
                    .multilineTextAlignment(.trailing)
                    .lineSpacing(10)
                    .foregroundColor(.primary)
            }
            .contentShape(Rectangle())
            .onTapGesture {
                onAction()
            }
            
            // Translations
            if viewModel.showTranslation {
                VStack(alignment: .leading, spacing: 8) {
                    ForEach(verses.dropFirst(), id: \.text) { v in
                        Text(v.text)
                            .font(.subheadline)
                            .foregroundColor(.secondary)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
                .padding(.leading, 40)
            }
        }
        .padding(.vertical, 8)
    }
}

struct VerseActionBottomSheet: View {
    let surahNumber: Int
    let surahName: String
    let ayaNumber: Int
    let verses: [VerseText]
    @ObservedObject var viewModel: QuranViewModel
    let onDismiss: () -> Void
    
    var isBookmarked: Bool {
        let prefix = "\(surahNumber):\(ayaNumber):"
        return viewModel.bookmarks.contains(where: { $0.hasPrefix(prefix) })
    }
    
    var body: some View {
        VStack(spacing: 0) {
            // Header
            Capsule()
                .fill(Color.gray.opacity(0.3))
                .frame(width: 40, height: 5)
                .padding(.top, 12)
            
            Text("\(surahName) \(surahNumber):\(ayaNumber)")
                .font(.headline)
                .padding()
            
            Divider()
            
            List {
                Button(action: {
                    UIPasteboard.general.string = verses[0].text
                    onDismiss()
                }) {
                    Label("Copy Arabic", systemImage: "doc.on.doc")
                }
                
                Button(action: {
                    let transText = verses.dropFirst().map { $0.text }.joined(separator: "\n")
                    UIPasteboard.general.string = transText
                    onDismiss()
                }) {
                    Label("Copy Translation", systemImage: "doc.on.clipboard")
                }
                
                Button(action: {
                    viewModel.toggleBookmark(surah: surahNumber, aya: ayaNumber, surahName: surahName)
                    onDismiss()
                }) {
                    Label(isBookmarked ? "Remove Bookmark" : "Add Bookmark", 
                          systemImage: isBookmarked ? "bookmark.fill" : "bookmark")
                }
                
                Button(action: onDismiss) {
                    Label("Close", systemImage: "xmark")
                        .foregroundColor(.red)
                }
            }
            .listStyle(PlainListStyle())
        }
        .background(Color.white)
    }
}
