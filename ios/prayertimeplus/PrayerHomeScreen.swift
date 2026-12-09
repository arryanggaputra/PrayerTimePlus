import SwiftUI

struct PrayerHomeScreen: View {
    @ObservedObject var viewModel: PrayerViewModel
    
    var body: some View {
        ZStack {
            Color(hex: 0xFCFCFC).edgesIgnoringSafeArea(.all) // Background
            
            VStack(spacing: 0) {
                // Header Area
                HeaderView(
                    viewModel: viewModel,
                    timeNow: viewModel.timeNow
                )
                
                // List Area
                PrayerListView(
                    viewModel: viewModel,
                    prayers: viewModel.prayers,
                    calculationMethod: viewModel.calculationMethodName,
                    isLoading: viewModel.isLoading,
                    errorMessage: viewModel.errorMessage,
                    timeNow: viewModel.timeNow,
                    onRetry: { viewModel.retry() }
                )
                
                Spacer()
            }
            .edgesIgnoringSafeArea(.top)
            
            // Coach Mark Overlay
            if viewModel.showCoachMark {
                CoachMarkOverlay(
                    message: "Tap the circle to mark prayers as completed!",
                    onDismiss: {
                        withAnimation {
                            viewModel.dismissCoachMark()
                        }
                    }
                )
            }
        }
    }
}

struct HeaderView: View {
    @ObservedObject var viewModel: PrayerViewModel
    let timeNow: Date
    
    private var dateFormatter: DateFormatter {
        let f = DateFormatter()
        f.dateFormat = "EEEE, d MMM" // e.g., Monday, 7 Jan
        return f
    }
    
    private var timeFormatter: DateFormatter {
        let f = DateFormatter()
        f.dateFormat = "HH:mm:ss"
        return f
    }
    
    var body: some View {
        ZStack {
            LinearGradient(
                gradient: Gradient(colors: [.greenPrimary, .greenSecondary]),
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            
            VStack {
                Spacer().frame(height: 60) // Top padding for status bar
                
                // Top Row: Date & Location
                HStack(alignment: .top) {
                    VStack(alignment: .leading) {
                        Text(dateFormatter.string(from: timeNow).uppercased())
                            .font(.caption)
                            .fontWeight(.medium)
                            .foregroundColor(.white.opacity(0.85))
                        
                        Text(viewModel.hijriDate ?? "—")
                            .font(.caption2)
                            .foregroundColor(.white.opacity(0.65))
                    }
                    
                    Spacer()
                    
                    // Location NavigationLink
                    NavigationLink(destination: LocationSettingsView(viewModel: viewModel)) {
                        HStack(spacing: 4) {
                            Image(systemName: "location.fill")
                                .resizable()
                                .frame(width: 12, height: 12)
                            Text(viewModel.locationText)
                                .font(.caption)
                                .lineLimit(1)
                        }
                        .foregroundColor(.white.opacity(0.8))
                        .padding(6)
                        .background(Color.white.opacity(0.1))
                        .cornerRadius(12)
                    }
                }
                .padding(.horizontal, 20)
                
                Spacer()
                
                // Center Time
                VStack(spacing: 8) {
                    Text("Current Time")
                        .foregroundColor(.white.opacity(0.9))
                        .font(.body)
                    
                    Text(timeFormatter.string(from: timeNow))
                        .font(.system(size: 48, weight: .bold, design: .serif))
                        .foregroundColor(.white)
                    
                    // Next Prayer
                    if let next = getNextPrayer(from: viewModel.prayers, timeNow: timeNow) {
                        Text("Next: \(next.name)")
                            .font(.caption)
                            .foregroundColor(.white.opacity(0.75))
                        
                        Text(getCountdown(target: next.timeText, timeNow: timeNow))
                            .font(.caption)
                            .padding(.horizontal, 8)
                            .padding(.vertical, 4)
                            .background(Color.white.opacity(0.15))
                            .cornerRadius(8)
                            .foregroundColor(.white)
                    } else {
                         Text("Next: —")
                            .font(.caption)
                             .foregroundColor(.white.opacity(0.75))
                    }
                }
                
                Spacer().frame(height: 40)
            }
        }
        .frame(height: 320)
    }
    
    private func getNextPrayer(from prayers: [PrayerItem], timeNow: Date) -> PrayerItem? {
        let sorted = getSortedPrayers(prayers)
        let nowMinutes = getMinutes(from: timeNow)
        
        // Find first prayer that is later than now
        return sorted.first { getMinutes(from: $0.timeText) > nowMinutes }
            ?? sorted.first // Loop back to first (Fajr) for next day
    }
    
    private func getCountdown(target: String, timeNow: Date) -> String {
        let nowMinutes = getMinutes(from: timeNow)
        var targetMinutes = getMinutes(from: target)
        
        if targetMinutes <= nowMinutes {
            targetMinutes += 24 * 60 // Next day
        }
        
        let diff = targetMinutes - nowMinutes
        let h = diff / 60
        let m = diff % 60
        let s = 59 - Calendar.current.component(.second, from: timeNow)
        
        return String(format: "%02d:%02d:%02d", h, m, s)
    }
    
    private func getMinutes(from timeStr: String) -> Int {
        let parts = timeStr.split(separator: ":")
        guard parts.count >= 2,
              let h = Int(parts[0]),
              let m = Int(parts[1]) else { return 0 }
        return h * 60 + m
    }
    
    private func getMinutes(from date: Date) -> Int {
        let cal = Calendar.current
        return cal.component(.hour, from: date) * 60 + cal.component(.minute, from: date)
    }
    
    // Sort logic same as Android (Fajr -> Isha)
    // Here we assume API returns order or we fix order.
    // The API Service already returns them in order.
    private func getSortedPrayers(_ prayers: [PrayerItem]) -> [PrayerItem] {
        return prayers
    }
}

struct PrayerListView: View {
    @ObservedObject var viewModel: PrayerViewModel
    let prayers: [PrayerItem]
    let calculationMethod: String
    let isLoading: Bool
    let errorMessage: String?
    let timeNow: Date
    let onRetry: () -> Void
    
    // Logic to find current prayer index
    var currentPrayerIndex: Int? {
        let nowMinutes = getMinutes(from: timeNow)
        // Find last prayer that is <= now
        let foundIndex = prayers.lastIndex { getMinutes(from: $0.timeText) <= nowMinutes }
        
        // If nil (no prayer passed today, e.g. 00:15), default to last index (Isha from yesterday)
        if foundIndex == nil && !prayers.isEmpty {
            return prayers.count - 1
        }
        return foundIndex
    }
    
    private func getMinutes(from timeStr: String) -> Int {
        let parts = timeStr.split(separator: ":")
        guard parts.count >= 2,
              let h = Int(parts[0]),
              let m = Int(parts[1]) else { return 0 }
        return h * 60 + m
    }
    
    private func getMinutes(from date: Date) -> Int {
        let cal = Calendar.current
        return cal.component(.hour, from: date) * 60 + cal.component(.minute, from: date)
    }
    
    var body: some View {
        VStack {
            if isLoading {
                ProgressView("Loading prayer times...")
                    .padding()
            } else if let error = errorMessage {
                VStack {
                    Text("Failed to load")
                        .font(.headline)
                    Text(error)
                        .font(.caption)
                        .foregroundColor(.red)
                        .multilineTextAlignment(.center)
                    Button("Retry") { onRetry() }
                        .padding()
                }
                .padding()
            } else if prayers.isEmpty {
                 Text("No prayer times available")
                    .padding()
                 Button("Retry") { onRetry() }
            } else {
                ScrollView {
                    VStack(spacing: 8) {
                        // Daily Progress Indicator (only when tracker enabled)
                        if viewModel.isPrayerTrackerEnabled {
                            DailyProgressIndicator(viewModel: viewModel)
                        }
                        
                        // Calculation Method Hint - NavigationLink
                        NavigationLink(destination: CalculationMethodSettingsView(viewModel: viewModel)) {
                            HStack {
                                Image(systemName: "info.circle.fill")
                                    .foregroundColor(.gray)
                                Text("Calculation Method")
                                    .font(.caption)
                                    .foregroundColor(.gray)
                                Spacer()
                                Text(calculationMethod)
                                    .font(.caption)
                                    .fontWeight(.medium)
                                    .foregroundColor(.primary)
                                    .multilineTextAlignment(.trailing)
                                Image(systemName: "chevron.right")
                                    .font(.caption)
                                    .foregroundColor(.gray)
                            }
                            .padding(.horizontal)
                            .padding(.bottom, 8)
                        }

                        // Hint Text
                        Text("For precise prayer times, please select the calculation method that matches your local standard.")
                            .font(.caption2)
                            .foregroundColor(.gray)
                            .multilineTextAlignment(.center)
                            .padding(.bottom, 8)

                        let currentIdx = currentPrayerIndex
                        ForEach(Array(prayers.enumerated()), id: \.element.id) { index, prayer in
                            let isCompleted = viewModel.prayerCompletions[prayer.name] ?? false
                            let canToggle = viewModel.canTogglePrayer(prayer: prayer, timeNow: timeNow)
                            
                            PrayerRow(
                                prayer: prayer,
                                isCurrent: currentIdx == index,
                                isCompleted: isCompleted,
                                canToggle: canToggle,
                                showCheckbox: viewModel.isPrayerTrackerEnabled,
                                onTap: {
                                    viewModel.togglePrayerCompletion(prayer: prayer)
                                }
                            )
                        }
                    }
                    .padding(20)
                }
            }
        }
        .background(Color.white)
        .cornerRadius(24)
        .offset(y: -24) // Overlap header
    }
}

// MARK: - Daily Progress Indicator
struct DailyProgressIndicator: View {
    @ObservedObject var viewModel: PrayerViewModel
    
    var completionCount: Int {
        viewModel.getDailyCompletionCount()
    }
    
    var totalPrayers: Int {
        // Count all prayers except Sunrise
        viewModel.prayers.filter { $0.name.lowercased() != "sunrise" }.count
    }
    
    var body: some View {
        HStack {
            Image(systemName: "chart.bar.fill")
                .foregroundColor(.greenPrimary)
            
            Text("Daily Progress")
                .font(.caption)
                .fontWeight(.medium)
                .foregroundColor(.gray)
            
            Spacer()
            
            Text("\(completionCount)/\(totalPrayers)")
                .font(.caption)
                .fontWeight(.bold)
                .foregroundColor(.greenPrimary)
                .padding(.horizontal, 8)
                .padding(.vertical, 4)
                .background(Color.greenPrimary.opacity(0.1))
                .cornerRadius(8)
        }
        .padding(.horizontal)
        .padding(.vertical, 8)
    }
}

struct PrayerRow: View {
    let prayer: PrayerItem
    let isCurrent: Bool
    let isCompleted: Bool
    let canToggle: Bool
    let showCheckbox: Bool
    let onTap: () -> Void
    
    func getIconName(_ name: String) -> String {
        switch name.lowercased() {
        case "fajr": return "sun.haze.fill"
        case "sunrise": return "sunrise.fill"
        case "dhuhr": return "sun.max.fill"
        case "asr": return "sun.min.fill"
        case "maghrib": return "sunset.fill"
        case "isha": return "moon.stars.fill"
        default: return "clock.fill"
        }
    }
    
    var checkboxIcon: String {
        if isCompleted {
            return "checkmark.circle.fill"
        } else {
            return "circle"
        }
    }
    
    var checkboxColor: Color {
        if isCompleted {
            return .greenPrimary
        } else if canToggle {
            return .gray.opacity(0.5)
        } else {
            return .gray.opacity(0.3)
        }
    }

    var body: some View {
        HStack {
            HStack(spacing: 12) {
                // Checkbox (only for non-Sunrise prayers AND when tracker is enabled)
                if showCheckbox && prayer.name.lowercased() != "sunrise" {
                    Button(action: onTap) {
                        Image(systemName: checkboxIcon)
                            .font(.system(size: 22))
                            .foregroundColor(checkboxColor)
                    }
                    .disabled(!canToggle)
                    .buttonStyle(PlainButtonStyle())
                }
                
                // Prayer icon
                Image(systemName: getIconName(prayer.name))
                    .foregroundColor(isCurrent ? .white.opacity(0.9) : .gray)
                
                VStack(alignment: .leading) {
                    Text(prayer.name)
                        .fontWeight(.semibold)
                        .foregroundColor(isCurrent ? .white : .primary)
                    
                    if isCurrent {
                        Text("Now")
                            .font(.caption)
                            .foregroundColor(.white.opacity(0.9))
                    }
                }
            }
            
            Spacer()
            
            Text(prayer.timeText)
                .font(.system(.body, design: .serif))
                .fontWeight(.bold)
                .foregroundColor(isCurrent ? .white : .primary)
        }
        .padding(.vertical, 10)
        .padding(.horizontal, 12)
        .background(
            Group {
                if isCurrent {
                    LinearGradient(
                        gradient: Gradient(colors: [.greenPrimary, .greenSecondary]),
                        startPoint: .leading,
                        endPoint: .trailing
                    )
                } else {
                    Color.offWhite
                }
            }
        )
        .cornerRadius(12)
        .shadow(color: Color.black.opacity(0.05), radius: 2, x: 0, y: 1)
        .opacity(showCheckbox && isCompleted && prayer.name.lowercased() != "sunrise" ? 0.5 : 1.0)
    }
}
