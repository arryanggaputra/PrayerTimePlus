import SwiftUI

struct SurahListItem: View {
    let metadata: SurahMetadata
    let onClick: () -> Unit
    let isSelected: Bool
    
    var body: some View {
        Button(action: onClick) {
            HStack(spacing: 16) {
                // Surah Number with Badge
                ZStack {
                    Circle()
                        .fill(Color.greenPrimary.opacity(0.1))
                        .frame(width: 40, height: 40)
                    
                    Text("\(metadata.number)")
                        .font(.system(size: 14, weight: .bold))
                        .foregroundColor(.greenPrimary)
                }
                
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
                    Text(metadata.arabicName)
                        .font(.custom("SurahNamesV4", size: 22)) // Using custom surah name font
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
