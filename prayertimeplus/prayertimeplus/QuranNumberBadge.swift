import SwiftUI

struct TwelvePointStar: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        let center = CGPoint(x: rect.midX, y: rect.midY)
        let outerRadius = min(rect.width, rect.height) / 2
        let innerRadius = outerRadius * 0.85 // Slightly inner for a classic star look
        let points = 12
        let count = points * 2
        
        for i in 0..<count {
            let angle = (CGFloat(i) * .pi * 2 / CGFloat(count)) - (.pi / 2)
            let radius = i % 2 == 0 ? outerRadius : innerRadius
            let x = center.x + cos(angle) * radius
            let y = center.y + sin(angle) * radius
            
            if i == 0 {
                path.move(to: CGPoint(x: x, y: y))
            } else {
                path.addLine(to: CGPoint(x: x, y: y))
            }
        }
        
        path.closeSubpath()
        return path
    }
}

struct QuranNumberBadge: View {
    let number: Int
    var badgeSize: CGFloat = 48
    
    var body: some View {
        ZStack {
            TwelvePointStar()
                .stroke(Color.greenPrimary.opacity(0.3), lineWidth: 1)
                .frame(width: badgeSize, height: badgeSize)
            
            // Convert to Arabic digits (٠١٢٣٤٥٦٧٨٩) using Uthmanic font for parity
            Text(toArabicDigits(number))
                .font(.custom("KFGQPCHAFSUthmanicScript-Regula", size: badgeSize * 0.4))
                .foregroundColor(.greenPrimary)
                .offset(y: -badgeSize * 0.09) // Optical adjustment matching Android (0.09f)
        }
    }
    
    private func toArabicDigits(_ number: Int) -> String {
        let arabicDigits = number.description.map { char -> String in
            let code = Int(char.unicodeScalars.first!.value)
            return String(UnicodeScalar(code + (0x0660 - 0x30))!)
        }.joined()
        return arabicDigits
    }
}
