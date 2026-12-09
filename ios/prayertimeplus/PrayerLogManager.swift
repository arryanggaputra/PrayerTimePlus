import Foundation
import Combine
import SwiftUI

/// Manages prayer completion logs with offline-first storage
class PrayerLogManager {
    
    private static let suiteName = "group.com.prayertimeplus.shared"
    private static let storageKey = "prayer_logs"
    
    private var sharedDefaults: UserDefaults {
        return UserDefaults(suiteName: PrayerLogManager.suiteName) ?? .standard
    }
    
    // MARK: - Data Structure
    // Storage format: [dateString: [prayerName: isCompleted]]
    // Example: {"2026-01-24": {"Fajr": true, "Dhuhr": false, ...}}
    
    private func loadLogs() -> [String: [String: Bool]] {
        guard let data = sharedDefaults.data(forKey: PrayerLogManager.storageKey),
              let logs = try? JSONDecoder().decode([String: [String: Bool]].self, from: data) else {
            return [:]
        }
        return logs
    }
    
    private func saveLogs(_ logs: [String: [String: Bool]]) {
        if let data = try? JSONEncoder().encode(logs) {
            sharedDefaults.set(data, forKey: PrayerLogManager.storageKey)
        }
    }
    
    // MARK: - Public Methods
    
    /// Check if a prayer is completed for a specific date
    func isCompleted(prayer: String, date: Date) -> Bool {
        let dateKey = dateString(from: date)
        let logs = loadLogs()
        return logs[dateKey]?[prayer] ?? false
    }
    
    /// Toggle completion status for a prayer on a specific date
    func toggleCompletion(prayer: String, date: Date) {
        let dateKey = dateString(from: date)
        var logs = loadLogs()
        
        // Initialize date entry if needed
        if logs[dateKey] == nil {
            logs[dateKey] = [:]
        }
        
        // Toggle the prayer status
        let currentStatus = logs[dateKey]?[prayer] ?? false
        logs[dateKey]?[prayer] = !currentStatus
        
        saveLogs(logs)
    }
    
    /// Get completion count for a specific date
    func getCompletionCount(date: Date) -> Int {
        let dateKey = dateString(from: date)
        let logs = loadLogs()
        let dayLogs = logs[dateKey] ?? [:]
        return dayLogs.values.filter { $0 }.count
    }
    
    /// Get all completions for a specific date
    func getCompletions(date: Date) -> [String: Bool] {
        let dateKey = dateString(from: date)
        let logs = loadLogs()
        return logs[dateKey] ?? [:]
    }
    
    // MARK: - Helpers
    
    private func dateString(from date: Date) -> String {
        let formatter = DateFormatter()
        formatter.dateFormat = "yyyy-MM-dd"
        formatter.timeZone = TimeZone.current
        return formatter.string(from: date)
    }
    
    // MARK: - Cleanup (Optional)
    
    /// Remove logs older than specified days (for privacy/storage management)
    func cleanupOldLogs(olderThanDays days: Int = 90) {
        var logs = loadLogs()
        let cutoffDate = Calendar.current.date(byAdding: .day, value: -days, to: Date()) ?? Date()
        let cutoffKey = dateString(from: cutoffDate)
        
        logs = logs.filter { dateKey, _ in
            dateKey >= cutoffKey
        }
        
        saveLogs(logs)
    }
}
