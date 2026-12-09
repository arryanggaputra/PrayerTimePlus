import Foundation

/// Helper utilities for determining prayer availability and time comparisons
struct PrayerAvailabilityHelper {
    
    /// Check if a prayer time has passed or is currently active
    /// - Parameters:
    ///   - prayerTime: Prayer time string in "HH:mm" format
    ///   - currentTime: Current date/time
    /// - Returns: True if prayer time has passed or is current
    static func isPrayerAvailable(prayerTime: String, currentTime: Date) -> Bool {
        let prayerMinutes = timeToMinutes(timeString: prayerTime)
        let currentMinutes = timeToMinutes(date: currentTime)
        
        // Prayer is available if its time has passed
        return currentMinutes >= prayerMinutes
    }
    
    /// Get the currently active prayer from a list
    /// - Parameters:
    ///   - prayers: Array of prayer items
    ///   - currentTime: Current date/time
    /// - Returns: The current prayer, or nil if none match
    static func getCurrentPrayer(prayers: [PrayerItem], currentTime: Date) -> PrayerItem? {
        let currentMinutes = timeToMinutes(date: currentTime)
        
        // Find the last prayer that has passed
        return prayers.lastIndex { prayer in
            timeToMinutes(timeString: prayer.timeText) <= currentMinutes
        }.map { prayers[$0] }
    }
    
    /// Convert time string to minutes since midnight
    /// - Parameter timeString: Time in "HH:mm" or "HH:mm:ss" format
    /// - Returns: Total minutes since midnight
    static func timeToMinutes(timeString: String) -> Int {
        let parts = timeString.split(separator: ":")
        guard parts.count >= 2,
              let hours = Int(parts[0]),
              let minutes = Int(parts[1]) else {
            return 0
        }
        return hours * 60 + minutes
    }
    
    /// Convert date to minutes since midnight
    /// - Parameter date: Date object
    /// - Returns: Total minutes since midnight
    static func timeToMinutes(date: Date) -> Int {
        let calendar = Calendar.current
        let hours = calendar.component(.hour, from: date)
        let minutes = calendar.component(.minute, from: date)
        return hours * 60 + minutes
    }
    
    /// Check if a prayer can be toggled (not a future prayer, not Sunrise)
    /// - Parameters:
    ///   - prayerName: Name of the prayer
    ///   - prayerTime: Prayer time string
    ///   - currentTime: Current date/time
    /// - Returns: True if the prayer can be toggled
    static func canTogglePrayer(prayerName: String, prayerTime: String, currentTime: Date) -> Bool {
        // Sunrise is never toggleable (informational only)
        if prayerName.lowercased() == "sunrise" {
            return false
        }
        
        // Only allow toggling if prayer time has passed or is current
        return isPrayerAvailable(prayerTime: prayerTime, currentTime: currentTime)
    }
}
