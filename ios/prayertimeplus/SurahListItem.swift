import SwiftUI

struct SurahListItem: View {
    let metadata: SurahMetadata
    let onClick: () -> Void // Fix: Use Swift's Void instead of Unit
    let isSelected: Bool
    
    var body: some View {
        Button(action: onClick) {
            HStack(spacing: 16) {
                // Surah Number with Badge
                QuranNumberBadge(number: metadata.number, badgeSize: 48)
                
                VStack(alignment: .leading, spacing: 2) {
                    Text(metadata.name)
                        .font(.headline)
                        .foregroundColor(.primary)
                    
                    Text(metadata.meaning)
                        .font(.caption)
                        .foregroundColor(.secondary)
                }
                
                Spacer()
                
                VStack(alignment: .trailing, spacing: 2) {
                    // Calligraphic Surah Name using v4 font mapped to surahXXX
                    Text(String(format: "surah%03d", metadata.number))
                        .font(.custom("surah-name-v4", size: 32))
                        .foregroundColor(.greenPrimary)
                    
                    Text("\(metadata.verseCount) Verses")
                        .font(.caption2)
                        .foregroundColor(.secondary)
                }
            }
            .padding()
            .background(isSelected ? Color.greenPrimary.opacity(0.05) : Color.white)
            .cornerRadius(12)
            .shadow(color: Color.black.opacity(0.03), radius: 2, x: 0, y: 1)
        }
        .buttonStyle(PlainButtonStyle())
    }
}
