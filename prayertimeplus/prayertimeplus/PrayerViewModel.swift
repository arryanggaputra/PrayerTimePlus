import Foundation
import SwiftUI
import Combine
import CoreLocation

@MainActor
class PrayerViewModel: ObservableObject {
    // API & Location
    private let apiService = APIService()
    private let locationManager = LocationManager()
    private var cancellables = Set<AnyCancellable>()
    
    // Prayer Tracking
    let prayerLogManager = PrayerLogManager()
    
    // State
    @Published var prayers: [PrayerItem] = []
    @Published var isLoading = false
    @Published var errorMessage: String?
    @Published var hijriDate: String?
    @Published var locationText: String = "Loading..."
    @Published var latitude: Double = -6.2088 // Jakarta default
    @Published var longitude: Double = 106.8456
    @Published var authorizationStatus: CLAuthorizationStatus = .notDetermined

    @Published var calculationMethodName: String = ""
    @Published var timeZone: TimeZone = .current
    
    // Prayer Completion State
    @Published var prayerCompletions: [String: Bool] = [:]
    @Published var isPrayerTrackerEnabled: Bool = false
    @Published var isQuranEnabled: Bool = false
    @Published var showCoachMark: Bool = false
    
    var isLocationDenied: Bool {
        // Only consider it denied if we WANT to use GPS but can't
        if !PrayerPreferences.useGps() { return false }
        return authorizationStatus == .denied || authorizationStatus == .restricted
    }
    
    // Timer
    @Published var timeNow = Date()
    private var timer: AnyCancellable?
    
    init() {
        setupTimer()
        setupLocation()
        isPrayerTrackerEnabled = PrayerPreferences.isPrayerTrackerEnabled()
        isQuranEnabled = PrayerPreferences.isQuranEnabled()
        if isPrayerTrackerEnabled {
            loadCompletionsForToday()
        }
        NotificationManager.shared.requestAuthorization()
    }
    
    func toggleQuran(enabled: Bool) {
        isQuranEnabled = enabled
        PrayerPreferences.saveQuranEnabled(enabled)
    }
    
    private func setupTimer() {
        timer = Timer.publish(every: 1.0, on: .main, in: .common)
            .autoconnect()
            .sink { [weak self] _ in
                guard let self = self else { return }
                let oldDate = Calendar.current.startOfDay(for: self.timeNow)
                self.timeNow = Date()
                let newDate = Calendar.current.startOfDay(for: self.timeNow)
                
                // Reload completions AND refresh prayers if day changed
                if oldDate != newDate {
                    self.loadCompletionsForToday()
                    self.fetchPrayers() // Refreshes calc + scheduling for next 10 days
                }
            }
    }
    
    private func setupLocation() {
        // Load saved preferences first
        let (savedLat, savedLon) = PrayerPreferences.getLocation()
        let savedCity = PrayerPreferences.getCity()
        let savedCountry = PrayerPreferences.getCountry()
        
        if savedLat != 0.0 && savedLon != 0.0 {
             self.latitude = savedLat
             self.longitude = savedLon
             self.locationText = "\(savedCity), \(savedCountry)"
             self.timeZone = PrayerPreferences.getTimeZone()
             fetchPrayers()
        } else {
            // Default load
            self.locationText = "\(savedCity), \(savedCountry)"
            self.timeZone = PrayerPreferences.getTimeZone()
            fetchPrayers()
        }
        
        // Only listen/request if GPS is enabled
        if PrayerPreferences.useGps() {
            startLocationUpdates()
        }
    }
    
    func refreshDataBackground() async -> UIBackgroundFetchResult {
        // Use saved location data since we might be in background
        let (savedLat, savedLon) = PrayerPreferences.getLocation()
        
        // If we have valid location, use it
        if savedLat != 0.0 && savedLon != 0.0 {
            await MainActor.run {
                self.latitude = savedLat
                self.longitude = savedLon
            }
        }
        
        // Local calculation is fast/instant
        await MainActor.run {
            self.calculatePrayers()
        }
        
        return .newData
    }
    
    func calculatePrayers() {
        print("Calculating prayer times for lat: \(latitude), lon: \(longitude)")
        let methodStr = PrayerPreferences.getCalculationMethod()
        let juristicStr = PrayerPreferences.getJuristicMethod()
        
        let method = CalculationMethod(rawValue: methodStr) ?? .MWL
        let juristic = JuristicMethod(rawValue: juristicStr) ?? .STANDARD
        
        self.calculationMethodName = method.displayName
        
        // Clear existing notifications once before scheduling new batch
        NotificationManager.shared.clearAllNotifications()
        
        // Schedule for next 10 days
        // iOS Limit: 64 local notifications. 
        // 6 prayers * 10 days = 60 notifications. Safe within limit.
        for val in 0...9 {
            guard let date = Calendar.current.date(byAdding: .day, value: val, to: Date()) else { continue }
            
            let rawMap = PrayerTimeCalculator.calculate(
                latitude: latitude,
                longitude: longitude,
                date: date,
                timeZone: self.timeZone,
                method: method,
                juristic: juristic
            )
            
            let order = ["Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"]
            let listItems = order.compactMap { name -> PrayerItem? in
                guard let time = rawMap[name] else { return nil }
                return PrayerItem(name: name, timeText: time)
            }
            
            let correctedPrayers = applyCorrections(to: listItems)
            
            // Update UI State ONLY for today (val == 0)
            if val == 0 {
                self.prayers = correctedPrayers
            }
            
            // Schedule notification for this specific date
            // Remove city/country from locationText (it's formatted as "City, Country")
            NotificationManager.shared.scheduleNotifications(prayers: correctedPrayers, locationName: self.locationText, for: date)
        }
    }

    func fetchPrayers() {
        isLoading = true
        errorMessage = nil
        
        // Immediate calculation
        calculatePrayers()
        
        // Fetch Hijri in background
        Task {
            do {
                self.hijriDate = try await apiService.fetchHijriDate()
            } catch {
                print("Error fetching Hijri: \(error)")
                // Don't show error message to user if just Hijri fails, as prayers are valid
            }
            self.isLoading = false
        }
    }
    
    func retry() {
        fetchPrayers()
    }
    
    func requestLocationUpdate() {
        self.fetchPrayers() // Force re-fetch immediately with current first, while waiting for better GPS
        locationManager.requestPermission()
        locationManager.startUpdating()
    }
    
    func applyCorrections(to prayers: [PrayerItem]) -> [PrayerItem] {
        return prayers.map { item in
            let offset = PrayerPreferences.getCorrection(for: item.name)
            if offset == 0 { return item }
            
            // Parse time
            let parts = item.timeText.split(separator: ":")
            guard parts.count >= 2,
                  let h = Int(parts[0]),
                  let m = Int(parts[1]) else { return item }
            
            // Apply offset
            var totalMinutes = h * 60 + m + offset
            
            // Normalize (simple wrap not needed for small offsets usually, but safe to do)
            // Handle negative wrap if needed (e.g. Fajr - 10 mins -> previous day late? 
            // For display purposes 23:55 is better than -5)
            // But usually we just clamp or let it roll. 
            // Let's assume standard day arithmetic:
            if totalMinutes < 0 { totalMinutes += 24 * 60 }
            if totalMinutes >= 24 * 60 { totalMinutes -= 24 * 60 }
            
            let newH = totalMinutes / 60
            let newM = totalMinutes % 60
            
            let newTimeText = String(format: "%02d:%02d", newH, newM)
            return PrayerItem(name: item.name, timeText: newTimeText)
        }
    }
    
    // Call this when returning from Settings to refresh the list without re-fetching API
    // Actually, since we don't store rawPrayers separate from self.prayers in this version,
    // we can either:
    // 1. Store rawPrayers in class
    // 2. Or just re-fetch (cheap enough for now as it hits cache usually or fast network)
    // 3. Or better: modifying `prayers` directly is hard because we lose original values.
    // Let's stick to re-fetching for simplicity as per plan. 
    // Optimization: Add a refresh() that logic. But for now fetchPrayers is fine.
    
    func scheduleNotifications() {
        // Re-run calculation to schedule for all days (Today, Tomorrow, +2)
        // This ensures consistent state if settings changed.
        self.calculatePrayers()
    }
    
    // MARK: - Manual Location
    func setManualLocation(latitude: Double, longitude: Double, city: String, country: String, timeZoneIdentifier: String) {
        // Save preference
        PrayerPreferences.saveManualLocation(latitude: latitude, longitude: longitude, city: city, country: country, timeZoneIdentifier: timeZoneIdentifier)
        
        // Stop GPS calls
        locationManager.stopUpdating()
        
        // Update local state
        self.latitude = latitude
        self.longitude = longitude
        self.locationText = "\(city), \(country)"
        
        if let tz = TimeZone(identifier: timeZoneIdentifier) {
            self.timeZone = tz
        } else {
            self.timeZone = .current
        }
        
        // Refresh
        self.fetchPrayers()
        
        // Force UI update for isLocationDenied check
        self.objectWillChange.send()
    }
    
    func toggleGps(enabled: Bool) {
        if enabled {
            PrayerPreferences.saveGpsLocation(latitude: self.latitude, longitude: self.longitude, city: PrayerPreferences.getCity(), country: PrayerPreferences.getCountry(), timeZoneIdentifier: TimeZone.current.identifier)
            startLocationUpdates()
        } else {
            // Keep current location as manual
            PrayerPreferences.saveLocation(city: PrayerPreferences.getCity(), country: PrayerPreferences.getCountry(), timeZoneIdentifier: self.timeZone.identifier)
            locationManager.stopUpdating()
        }
        // Force refresh of isLocationDenied
        self.objectWillChange.send()
    }
    
    private func startLocationUpdates() {
        // Listen to live location updates
        // Re-attach subscriptions if needed, but simplistically just ensuring we request permission/start
        
        locationManager.$location
            .compactMap { $0 }
            .sink { [weak self] loc in
                guard let self = self, PrayerPreferences.useGps() else { return } // Double check flag
                // Only update if moved significantly or first load
                let newLat = loc.coordinate.latitude
                let newLon = loc.coordinate.longitude
                
                if abs(newLat - self.latitude) > 0.001 || abs(newLon - self.longitude) > 0.001 {
                    self.latitude = newLat
                    self.longitude = newLon
                    self.timeZone = .current // Assume GPS location matches current device timezone
                    self.fetchPrayers()
                }
            }
            .store(in: &cancellables)
            
        locationManager.$diffLocation
            .compactMap { $0 }
            .assign(to: &$locationText)
            
        locationManager.$authorizationStatus
            .assign(to: &$authorizationStatus)
            
        locationManager.requestPermission()
        locationManager.startUpdating()
    }
    
    // MARK: - Prayer Tracking
    
    /// Load prayer completions for today
    func loadCompletionsForToday() {
        let today = Date()
        prayerCompletions = prayerLogManager.getCompletions(date: today)
    }
    
    /// Toggle prayer completion with haptic feedback
    func togglePrayerCompletion(prayer: PrayerItem) {
        let today = Date()
        
        // Check if prayer can be toggled
        guard canTogglePrayer(prayer: prayer, timeNow: today) else {
            // Error haptic for future prayers
            let generator = UINotificationFeedbackGenerator()
            generator.notificationOccurred(.error)
            
            // TODO: Show toast "Time not yet reached"
            print("Cannot toggle future prayer: \(prayer.name)")
            return
        }
        
        // Success haptic
        let generator = UIImpactFeedbackGenerator(style: .light)
        generator.impactOccurred()
        
        // Toggle in storage
        prayerLogManager.toggleCompletion(prayer: prayer.name, date: today)
        
        // Update local state for instant UI update
        let isCompleted = prayerLogManager.isCompleted(prayer: prayer.name, date: today)
        prayerCompletions[prayer.name] = isCompleted
    }
    
    /// Check if a prayer can be toggled
    func canTogglePrayer(prayer: PrayerItem, timeNow: Date) -> Bool {
        return PrayerAvailabilityHelper.canTogglePrayer(
            prayerName: prayer.name,
            prayerTime: prayer.timeText,
            currentTime: timeNow
        )
    }
    
    /// Toggle Prayer Tracker feature on/off
    func togglePrayerTracker(enabled: Bool) {
        isPrayerTrackerEnabled = enabled
        PrayerPreferences.savePrayerTrackerEnabled(enabled)
        
        if enabled {
            loadCompletionsForToday()
            
            // Show coach mark if first time enabling
            if !PrayerPreferences.isCoachMarkShown() {
                showCoachMark = true
            }
        } else {
            showCoachMark = false
        }
    }
    
    /// Dismiss coach mark
    func dismissCoachMark() {
        showCoachMark = false
        PrayerPreferences.saveCoachMarkShown(true)
    }
    
    /// Get daily completion count
    func getDailyCompletionCount() -> Int {
        return prayerLogManager.getCompletionCount(date: Date())
    }
    
    // MARK: - Streak & Statistics
    
    /// Get current streak (consecutive days with 5/5 prayers)
    func getCurrentStreak() -> Int {
        var streak = 0
        var currentDate = Date()
        
        while true {
            let count = prayerLogManager.getCompletionCount(date: currentDate)
            if count == 5 { // All 5 prayers completed
                streak += 1
                guard let previousDay = Calendar.current.date(byAdding: .day, value: -1, to: currentDate) else {
                    break
                }
                currentDate = previousDay
            } else {
                break
            }
        }
        
        return streak
    }
    
    /// Get best streak ever
    func getBestStreak() -> Int {
        // This would require storing historical data
        // For now, return current streak as best
        // TODO: Implement proper best streak tracking in preferences
        return getCurrentStreak()
    }
    
    /// Get total number of prayers completed (last 30 days)
    func getTotalCompletions() -> Int {
        var total = 0
        for dayOffset in 0..<30 {
            if let date = Calendar.current.date(byAdding: .day, value: -dayOffset, to: Date()) {
                total += prayerLogManager.getCompletionCount(date: date)
            }
        }
        return total
    }
    
    /// Get number of perfect days (5/5 prayers) in last 30 days
    func getPerfectDays() -> Int {
        var perfectDays = 0
        for dayOffset in 0..<30 {
            if let date = Calendar.current.date(byAdding: .day, value: -dayOffset, to: Date()) {
                let count = prayerLogManager.getCompletionCount(date: date)
                if count == 5 {
                    perfectDays += 1
                }
            }
        }
        return perfectDays
    }
}
