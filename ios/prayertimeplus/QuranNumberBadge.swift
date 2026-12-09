import SwiftUI

struct QuranNumberBadge: View {
    let number: Int
    var badgeSize: CGFloat = 48
    
    var body: some View {
        // Convert to Arabic digits (٠١٢٣٤٥٦٧٨٩) using Uthmanic font for parity
        Text(toArabicDigits(number))
            .font(.custom("KFGQPCHAFSUthmanicScript-Regula", size: badgeSize * 0.4))
            .foregroundColor(.greenPrimary)
            .frame(width: badgeSize, height: badgeSize)
            .offset(y: -badgeSize * 0.09) // Optical adjustment matching Android (0.09f)
    }
    
    private func toArabicDigits(_ number: Int) -> String {
        let arabicDigits = number.description.map { char -> String in
            let code = Int(char.unicodeScalars.first!.value)
            return String(UnicodeScalar(code + (0x0660 - 0x30))!)
        }.joined()
        return arabicDigits
    }
}
