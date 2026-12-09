import Foundation
import UserNotifications

class NotificationManager {
    static let shared = NotificationManager()
    
    // Request permission for local notifications
    func requestAuthorization() {
        let center = UNUserNotificationCenter.current()
        center.requestAuthorization(options: [.alert, .sound, .badge]) { granted, error in
            if let error = error {
                print("Notification permission error: \(error.localizedDescription)")
            }
            if granted {
                print("Notification permission granted")
            } else {
                print("Notification permission denied")
            }
        }
    }
    
    // Clear all pending notifications
    func clearAllNotifications() {
        UNUserNotificationCenter.current().removeAllPendingNotificationRequests()
    }

    // Schedule notifications for the provided list of prayers on a specific date
    func scheduleNotifications(prayers: [PrayerItem], locationName: String = "your location", for date: Date) {
        let center = UNUserNotificationCenter.current()
        
        // Note: We do NOT remove all pending notifications here anymore.
        // The caller should call clearAllNotifications() once before scheduling a batch of days.
        
        for prayer in prayers {
            // Check if notification is enabled for this specific prayer
            if !PrayerPreferences.getNotificationEnabled(for: prayer.name) {
                continue
            }
            
            // Parse time relative to the specific date
            guard let notificationDate = parseTime(prayer.timeText, relativeTo: date) else { continue }
            
            // If the time is in the past, don't schedule.
            if notificationDate < Date() {
                continue
            }
            
            let content = UNMutableNotificationContent()
            content.title = "\(prayer.name) Time"
            content.body = "\(prayer.name) time in \(locationName)"
            
            if PrayerPreferences.isAdzanSoundEnabled() {
                 content.sound = UNNotificationSound(named: UNNotificationSoundName(rawValue: "adzan_short.caf"))
            } else {
                content.sound = .default
            }
            
            if #available(iOS 15.0, *) {
                content.interruptionLevel = .timeSensitive
            }
            
            let calendar = Calendar.current
            let components = calendar.dateComponents([.year, .month, .day, .hour, .minute], from: notificationDate)
            
            let trigger = UNCalendarNotificationTrigger(dateMatching: components, repeats: false)
            
            // Unique identifier per prayer per day
            let identifier = "prayer_\(prayer.name)_\(Int(notificationDate.timeIntervalSince1970))"
            
            let request = UNNotificationRequest(identifier: identifier, content: content, trigger: trigger)
            
            center.add(request) { error in
                if let error = error {
                    print("Error scheduling notification for \(prayer.name): \(error)")
                }
            }
        }
    }
    
    func testNotification() {
        let center = UNUserNotificationCenter.current()
        
        let content = UNMutableNotificationContent()
        content.title = "Test Adzan"
        content.body = "Testing notification sound"
        
        if PrayerPreferences.isAdzanSoundEnabled() {
            print("Scheduling test notification with Adzan sound")
            content.sound = UNNotificationSound(named: UNNotificationSoundName(rawValue: "adzan_short.caf"))
        } else {
            print("Scheduling test notification with default sound")
            content.sound = .default
        }
        
        if #available(iOS 15.0, *) {
            content.interruptionLevel = .timeSensitive
        }
        
        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 5, repeats: false)
        
        let request = UNNotificationRequest(identifier: "test_adzan", content: content, trigger: trigger)
        
        center.add(request) { error in
            if let error = error {
                print("Error scheduling test notification: \(error)")
            } else {
                print("Test notification scheduled successfully")
            }
        }
    }
    
    private func parseTime(_ timeText: String, relativeTo date: Date) -> Date? {
        // timeText is "HH:mm"
        let parts = timeText.split(separator: ":")
        guard parts.count == 2,
              let hour = Int(parts[0]),
              let minute = Int(parts[1]) else { return nil }
        
        let calendar = Calendar.current
        var components = calendar.dateComponents([.year, .month, .day], from: date)
        components.hour = hour
        components.minute = minute
        components.second = 0
        
        return calendar.date(from: components)
    }
}
