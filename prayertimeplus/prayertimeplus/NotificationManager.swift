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
    
    // Schedule notifications for the provided list of prayers
    func scheduleNotifications(prayers: [PrayerItem], locationName: String = "your location") {
        let center = UNUserNotificationCenter.current()
        
        // Remove all pending notifications to avoid duplicates/stale data
        center.removeAllPendingNotificationRequests()
        
        for prayer in prayers {
            // Check if notification is enabled for this specific prayer
            if !PrayerPreferences.getNotificationEnabled(for: prayer.name) {
                continue
            }
            
            guard let date = parseTime(prayer.timeText) else { continue }
            
            // Should note: this uses the device's current date for day/month/year
            // and the API's time for hour/minute.
            
            // If the time is in the past for today, don't schedule (unless we want to handle tomorrow, 
            // but we don't have tomorrow's specific time from the API yet. 
            // Skipping past times prevents immediate triggering).
            if date < Date() {
                continue
            }
            
            let content = UNMutableNotificationContent()
            content.title = "\(prayer.name) Time"
            content.body = "\(prayer.name) time in \(locationName)"
            
            if PrayerPreferences.isAdzanSoundEnabled() {
                // Using .caf format for better reliability and avoiding truncation on some devices
                content.sound = UNNotificationSound(named: UNNotificationSoundName(rawValue: "adzan_short.caf"))
            } else {
                content.sound = .default
            }
            
            // Set interruption level to Time Sensitive to help with delivery priority
            if #available(iOS 15.0, *) {
                content.interruptionLevel = .timeSensitive
            }
            
            let calendar = Calendar.current
            let components = calendar.dateComponents([.year, .month, .day, .hour, .minute], from: date)
            
            let trigger = UNCalendarNotificationTrigger(dateMatching: components, repeats: false)
            
            let request = UNNotificationRequest(identifier: "prayer_\(prayer.name)", content: content, trigger: trigger)
            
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
            // Log for debugging
            print("Scheduling test notification with Adzan sound")
            content.sound = UNNotificationSound(named: UNNotificationSoundName(rawValue: "adzan_short.caf"))
        } else {
            print("Scheduling test notification with default sound")
            content.sound = .default
        }
        
        if #available(iOS 15.0, *) {
            content.interruptionLevel = .timeSensitive
        }
        
        // Trigger in 5 seconds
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
    
    private func parseTime(_ timeText: String) -> Date? {
        // timeText is likely "HH:mm"
        let formatter = DateFormatter()
        formatter.dateFormat = "HH:mm"
        
        guard let timeDate = formatter.date(from: timeText) else { return nil }
        
        // Combine with today's date
        let calendar = Calendar.current
        let now = Date()
        var components = calendar.dateComponents([.year, .month, .day], from: now)
        let timeComponents = calendar.dateComponents([.hour, .minute], from: timeDate)
        
        components.hour = timeComponents.hour
        components.minute = timeComponents.minute
        
        return calendar.date(from: components)
    }
}
