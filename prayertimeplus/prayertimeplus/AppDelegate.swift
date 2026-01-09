import UIKit
import UserNotifications

class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    
    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey : Any]? = nil) -> Bool {
        // Set the delegate
        UNUserNotificationCenter.current().delegate = self
        return true
    }
    
    // Handle foreground notifications
    func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification, withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void) {
        // Show banner and play sound even when app is in foreground
        if #available(iOS 14.0, *) {
            completionHandler([.banner, .sound, .list])
        } else {
            completionHandler([.alert, .sound])
        }
    }
    
    // Handle notification tap
    func userNotificationCenter(_ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse, withCompletionHandler completionHandler: @escaping () -> Void) {
        completionHandler()
    }
    
    // Background Fetch
    func application(_ application: UIApplication, performFetchWithCompletionHandler completionHandler: @escaping (UIBackgroundFetchResult) -> Void) {
        // We need a ViewModel instance. 
        // Since ViewModel is owned by SwiftUI View, we can instantiate a temporary one or access shared if architected that way.
        // For simplicity and since we want to just fetch and schedule, creating a new instance is "okay" but might duplicate state.
        // Better approach: Make ViewModel accessible or logic in a Manager. 
        // Given constraints: Create a new ViewModel instance just for the fetch logic (it uses shared APIService/LocationManager internally anyway, wait APIService is plain class).
        // Actually APIService is stateless. PrayerPreferences is static.
        
        let viewModel = PrayerViewModel()
        Task {
            let result = await viewModel.refreshDataBackground()
            completionHandler(result)
        }
    }
}
