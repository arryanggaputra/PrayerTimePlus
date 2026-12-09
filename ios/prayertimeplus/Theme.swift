import SwiftUI

extension Color {
    // New palette matching Android
    static let greenPrimary = Color(hex: 0x075E54)
    static let greenSecondary = Color(hex: 0x128C7E)
    static let goldAccent = Color(hex: 0xD4AF37)
    static let lightGold = Color(hex: 0xF0E6D2)
    static let offWhite = Color(hex: 0xFCFCFC)
    static let darkText = Color(hex: 0x1B1B1B)
    
    // Helper init
    init(hex: UInt, alpha: Double = 1) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xff) / 255,
            green: Double((hex >> 08) & 0xff) / 255,
            blue: Double((hex >> 00) & 0xff) / 255,
            opacity: alpha
        )
    }
}
