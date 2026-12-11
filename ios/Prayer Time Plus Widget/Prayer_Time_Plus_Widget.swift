//
//  Prayer_Time_Plus_Widget.swift
//  Prayer Time Plus Widget
//
//  Created by Arryangga Putra on 07-01-2026.
//

import WidgetKit
import SwiftUI

// MARK: - Provider
// MARK: - Provider
struct Provider: TimelineProvider {
    let service = WidgetAPIService()
    
    func placeholder(in context: Context) -> SimpleEntry {
        SimpleEntry(date: Date(), prayerTimes: WidgetTimelineLogic.mockPrayerTimes(), hijriDate: "1 Rajab 1447 AH", location: "Jakarta")
    }

    func getSnapshot(in context: Context, completion: @escaping (SimpleEntry) -> Void) {
        let entry = SimpleEntry(date: Date(), prayerTimes: WidgetTimelineLogic.mockPrayerTimes(), hijriDate: "1 Rajab 1447 AH", location: "Jakarta")
        completion(entry)
    }
    
    func getTimeline(in context: Context, completion: @escaping (Timeline<SimpleEntry>) -> Void) {
        Task {
            let timeline = await WidgetTimelineLogic.generateTimeline(service: service)
            completion(timeline)
        }
    }
}

// MARK: - Shared Logic
struct WidgetTimelineLogic {
    static func generateTimeline(service: WidgetAPIService) async -> Timeline<SimpleEntry> {
        var entries: [SimpleEntry] = []
        let currentDate = Date()
        
        var prayerTimes: [WidgetPrayerItem] = []
        var hijriDate: String? = nil
        await service.refreshLocationIfNeeded()
        let locationInfo = service.getLocationInfo()
        let locationText = locationInfo.city
        
        do {
            prayerTimes = try await service.fetchTimings()
            hijriDate = try await service.fetchHijriDate()
        } catch {
            print("Widget fetch failed: \(error)")
        }
        
        for minuteOffset in stride(from: 0, to: 60 * 4, by: 15) {
            let entryDate = Calendar.current.date(byAdding: .minute, value: minuteOffset, to: currentDate)!
            let entry = SimpleEntry(date: entryDate, prayerTimes: prayerTimes, hijriDate: hijriDate, location: locationText)
            entries.append(entry)
        }

        // Reload every 30 minutes so a change of location shows up while travelling.
        let nextRefresh = Calendar.current.date(byAdding: .minute, value: 30, to: currentDate)!
        return Timeline(entries: entries, policy: .after(nextRefresh))
    }
    
    static func mockPrayerTimes() -> [WidgetPrayerItem] {
        return [
            WidgetPrayerItem(name: "Fajr", timeText: "04:30"),
            WidgetPrayerItem(name: "Sunrise", timeText: "06:00"),
            WidgetPrayerItem(name: "Dhuhr", timeText: "12:00"),
            WidgetPrayerItem(name: "Asr", timeText: "15:30"),
            WidgetPrayerItem(name: "Maghrib", timeText: "18:15"),
            WidgetPrayerItem(name: "Isha", timeText: "19:30")
        ]
    }
}

// MARK: - Entry
struct SimpleEntry: TimelineEntry {
    let date: Date
    // Removed configuration as it was unused and caused iOS 15 compatibility issues
    let prayerTimes: [WidgetPrayerItem]
    let hijriDate: String?
    let location: String
}

// MARK: - Shared Helpers
struct WidgetHelpers {
    static func timeToMinutes(_ time: String) -> Int {
        let parts = time.split(separator: ":")
        guard parts.count == 2,
              let h = Int(parts[0]),
              let m = Int(parts[1]) else { return 0 }
        return h * 60 + m
    }
    
    static func getNextPrayer(at date: Date, prayers: [WidgetPrayerItem]) -> WidgetPrayerItem? {
        let calendar = Calendar.current
        let currentMinutes = calendar.component(.hour, from: date) * 60 + calendar.component(.minute, from: date)
        
        if let next = prayers.first(where: { timeToMinutes($0.timeText) > currentMinutes }) {
            return next
        }
        return prayers.first
    }
    
    static func getNextPrayerDate(at date: Date, prayers: [WidgetPrayerItem]) -> Date? {
        let calendar = Calendar.current
        let currentMinutes = calendar.component(.hour, from: date) * 60 + calendar.component(.minute, from: date)
        
        // Find next prayer (today)
        if let next = prayers.first(where: { timeToMinutes($0.timeText) > currentMinutes }) {
            return createDate(from: next.timeText, baseDate: date)
        }
        
        // No more prayers today, find first prayer of tomorrow
        if let first = prayers.first {
            if let d = createDate(from: first.timeText, baseDate: date) {
                return calendar.date(byAdding: .day, value: 1, to: d)
            }
        }
        return nil
    }
    
    static func createDate(from timeText: String, baseDate: Date) -> Date? {
        let parts = timeText.split(separator: ":")
        guard parts.count == 2,
              let h = Int(parts[0]),
              let m = Int(parts[1]) else { return nil }
        
        return Calendar.current.date(bySettingHour: h, minute: m, second: 0, of: baseDate)
    }
    
    static func getShortName(_ name: String) -> String {
        switch name {
        case "Fajr": return "Faj"
        case "Sunrise": return "Sun"
        case "Dhuhr": return "Dhu"
        case "Asr": return "Asr"
        case "Maghrib": return "Mag"
        case "Isha": return "Ish"
        default: return name.prefix(3).uppercased()
        }
    }
    
    static func getTwoLetterName(_ name: String) -> String {
        switch name {
        case "Fajr": return "Fa"
        case "Sunrise": return "Su"
        case "Dhuhr": return "Dh"
        case "Asr": return "As"
        case "Maghrib": return "Ma"
        case "Isha": return "Is"
        default: return String(name.prefix(2))
        }
    }
    
    static func getProgress(at date: Date, prayers: [WidgetPrayerItem]) -> Double {
        let calendar = Calendar.current
        let currentMinutes = calendar.component(.hour, from: date) * 60 + calendar.component(.minute, from: date)
        
        // Find current prayer index
        let lastPassedIndex = prayers.lastIndex(where: { timeToMinutes($0.timeText) <= currentMinutes })
        
        guard let currentIndex = lastPassedIndex else {
            // Before Fajr (after midnight), progress towards Fajr from previous Isha (yesterday)
            // For simplicity, we can show 0 or full progress, or handle wrap around.
            // Let's rely on the gap between last prayer (Isha) and first (Fajr) if possible,
            // but for a simple day-based logic, simplest is finding the range between previous and next.
            
            // If before Fajr, the "current" period is Isha from yesterday to Fajr today.
            // Without yesterday's data, we can approximate or just show 0.
            return 0.0
        }
        
        // If it's the last prayer of the day (Isha), progress towards Fajr tomorrow?
        if currentIndex == prayers.count - 1 {
            // From Isha to Fajr (next day)
            // Complex without next day's Fajr time. Let's show completed or simple invalid for now.
            return 1.0
        }
        
        let currentPrayerTime = timeToMinutes(prayers[currentIndex].timeText)
        let nextPrayerTime = timeToMinutes(prayers[currentIndex + 1].timeText)
        
        let totalDifference = Double(nextPrayerTime - currentPrayerTime)
        let passed = Double(currentMinutes - currentPrayerTime)
        
        if totalDifference <= 0 { return 0.0 }
        
        return min(max(passed / totalDifference, 0.0), 1.0)
    }

    static func isCurrentPrayer(index: Int, prayers: [WidgetPrayerItem], at date: Date) -> Bool {
        let calendar = Calendar.current
        let currentMinutes = calendar.component(.hour, from: date) * 60 + calendar.component(.minute, from: date)
        
        let lastPassedIndex = prayers.lastIndex(where: { timeToMinutes($0.timeText) <= currentMinutes })
        
        if let passedIndex = lastPassedIndex {
            return index == passedIndex
        } else {
            // No prayer passed today (00:00 - Fajr), so active is Isha (last item)
            return index == (prayers.count - 1)
        }
    }
    
    static func isNextIsCurrent(index: Int, prayers: [WidgetPrayerItem], at date: Date) -> Bool {
        return isCurrentPrayer(index: index + 1, prayers: prayers, at: date)
    }
}

// MARK: - Widget View
struct Prayer_Time_Plus_WidgetEntryView : View {
    var entry: Provider.Entry
    @Environment(\.widgetFamily) var family
    
    // Colors based on Android XML
    let activeGreen = Color(red: 3/255, green: 158/255, blue: 140/255) // #039e8c
    let inactiveText = Color(red: 249/255, green: 249/255, blue: 249/255) // #f9f9f9
    let accentGreen = Color(red: 111/255, green: 207/255, blue: 151/255) // #6FCF97 for Next Prayer Name
    
    // Gradient Background (Matches Android: #075E54 -> #128C7E)
    let backgroundGradient = LinearGradient(
        gradient: Gradient(colors: [
            Color(red: 7/255, green: 94/255, blue: 84/255),  // #075E54
            Color(red: 18/255, green: 140/255, blue: 126/255) // #128C7E
        ]),
        startPoint: .topLeading,
        endPoint: .bottomTrailing
    )

    var body: some View {
        systemWidgetView
            .widgetBackground(backgroundForFamily)
    }

    var backgroundForFamily: some View {
        return AnyView(backgroundGradient)
    }

    var systemWidgetView: some View {
        GeometryReader { geometry in
            let totalWidth = geometry.size.width
            
            VStack(spacing: 0) {
                // MARK: Top Section (Always Visible)
                if family == .systemSmall {
                    // SMALL WIDGET: Vertical Stack
                    VStack(alignment: .leading, spacing: 0) {
                        nextPrayerView(availableWidth: totalWidth - 32)
                        Spacer()
                        locationView
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, 16)
                    .padding(.top, 14)
                    .padding(.bottom, 14)
                } else {
                    // MEDIUM WIDGET: Horizontal Stack
                    HStack(alignment: .top) {
                        // Left: Next Prayer Info (HERO)
                        // Use ~60% of width for the text area to prevent clipping
                        nextPrayerView(availableWidth: (totalWidth - 32) * 0.6)
                        
                        Spacer()
                        
                        // Right: Location and Icon
                        locationView
                            .frame(maxHeight: .infinity, alignment: .topTrailing)
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 14)
                    .padding(.bottom, 8)
                }
                
                // MARK: Divider & Bottom Section (Medium Only)
                if family == .systemMedium {
                    // Divider ( Subtle )
                    Rectangle()
                        .fill(Color.white.opacity(0.1))
                        .frame(height: 1)
                    
                    // Prayer Times Row - Full Height Filling
                    HStack(spacing: 0) {
                        ForEach(Array(entry.prayerTimes.enumerated()), id: \.element.id) { index, item in
                            let isCurrent = WidgetHelpers.isCurrentPrayer(index: index, prayers: entry.prayerTimes, at: entry.date)
                            
                            VStack(spacing: 0) {
                                Text(WidgetHelpers.getShortName(item.name))
                                    .font(.system(size: 11, weight: .bold))
                                    .foregroundColor(isCurrent ? .white : inactiveText)
                                    .textCase(.uppercase).minimumScaleFactor(0.5)
                                
                                
                                Text(item.timeText)
                                    .font(.system(size: 12, weight: .semibold)) // Clearer numbers
                                    .foregroundColor(isCurrent ? .white : inactiveText)
                                    .minimumScaleFactor(0.5)
                            }
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                            .background(isCurrent ? activeGreen : Color.black.opacity(0.15)) // Slight dark tint for others?
                            .overlay(
                                // Right border separator except for last item
                                Group {
                                    if index < 5 && !isCurrent && !WidgetHelpers.isNextIsCurrent(index: index, prayers: entry.prayerTimes, at: entry.date) {
                                        Rectangle()
                                            .fill(Color.white.opacity(0.05))
                                            .frame(width: 1)
                                            .frame(maxHeight: .infinity, alignment: .trailing)
                                    }
                                }, alignment: .trailing
                            )
                        }
                    }
                    
                }
            }
        }
    }
 
     // MARK: - Subviews
     
     func nextPrayerView(availableWidth: CGFloat) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            let nextPrayer = WidgetHelpers.getNextPrayer(at: entry.date, prayers: entry.prayerTimes)
            
            HStack {
                Text(nextPrayer?.name ?? "Loading")
                    .font(.system(size: 16, weight: .medium)) // Larger
                    .foregroundColor(accentGreen)
                    .padding(.bottom, 2)
                
                if let hijri = entry.hijriDate {
                    Text("- \(hijri)")
                        .font(.system(size: 16, weight: .medium))
                        .foregroundColor(accentGreen)
                        .padding(.bottom, 2)
                        .lineLimit(1)
                }
            }
            
            // Dynamic Font Size Calculation
            // Base divisor: 3.5 provides a safe ratio for 5 chars (00:00) with monospaced digits.
            // Min: 26 (safer for SE 1 Gen), Max: 60 (large on Pro Max)
            let fontSize = max(26, min(availableWidth / 3.5, 38))

            Text(nextPrayer?.timeText ?? "--:--")
                .font(.system(size: fontSize, weight: .semibold))
                .monospacedDigit()
                .foregroundColor(.white)
                .padding(.bottom, 2)
            
            if let targetDate = WidgetHelpers.getNextPrayerDate(at: entry.date, prayers: entry.prayerTimes) {
                HStack(spacing: 0) {
                    Text("In ")
                    Text(targetDate, style: .timer)
                        .multilineTextAlignment(.leading)
                }
                .font(.system(size: family == .systemSmall ? 11 : 16, weight: .medium))
                .foregroundColor(.white.opacity(0.95))
                .lineLimit(1)
                .minimumScaleFactor(0.8)
                .monospacedDigit()
            } else {
                Text("Loading...")
                    .font(.system(size: 12))
                    .foregroundColor(.white)
            }
        }
    }
     
     var locationView: some View {
         // Right: Location and Icon
         // Use leading alignment for small widget consistency
         VStack(alignment: family == .systemSmall ? .leading : .trailing, spacing: 6) {
             
             // Location text
             HStack(spacing: 4) {
                 Image(systemName: "location.fill")
                     .resizable()
                     .frame(width: 10, height: 10)
                     .foregroundColor(Color(white: 0.8))
                 
                 Text(entry.location)
                     .font(.system(size: 11, weight: .medium))
                     .foregroundColor(Color(white: 0.9))
                     .lineLimit(1)
             }
         }
     }
    
   
}

// MARK: - Classic Widget Configuration
struct Prayer_Time_Plus_Widget: Widget {
    let kind: String = "Prayer_Time_Plus_Widget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: Provider()) { entry in
            Prayer_Time_Plus_WidgetEntryView(entry: entry)
        }
        .configurationDisplayName("Prayer Times")
        .description("See upcoming prayer times and countdown.")
        .supportedFamilies(supportedFamilies)
        .contentMarginsDisabled()
    }
    
    var supportedFamilies: [WidgetFamily] {
        return [.systemSmall, .systemMedium]
    }
}

// MARK: - New Grid Widget Entry View
struct GridWidgetEntryView: View {
    var entry: Provider.Entry
    @Environment(\.widgetFamily) var family
    
    var body: some View {
        if #available(iOS 16.0, *) {
            switch family {
            case .accessoryRectangular:
                GridAccessoryRectangularView(entry: entry)
            default:
                MediumGridWidgetView(entry: entry)
            }
        } else {
            MediumGridWidgetView(entry: entry)
        }
    }
}

// MARK: - Home Screen Grid Layout (Medium)
struct MediumGridWidgetView: View {
    var entry: Provider.Entry
    
    // Grid Columns
    // Col 1: Fajr(0) & Asr(3)
    // Col 2: Sunrise(1) & Maghrib(4)
    // Col 3: Dhuhr(2) & Isha(5)
    
    var body: some View {
        HStack(spacing: 16) {
            
            VStack(alignment: .leading, spacing: 6) {
                // Row 1: Fajr (0) & Asr (3)
                makeGridRow(idx1: 0, idx2: 3)
                // Row 2: Sunrise (1) & Maghrib (4)
                makeGridRow(idx1: 1, idx2: 4)
                // Row 3: Dhuhr (2) & Isha (5)
                makeGridRow(idx1: 2, idx2: 5)
            }
            .frame(alignment: .leading)
            
            VStack(alignment: .trailing, spacing: 4) {
                let nextPrayer = WidgetHelpers.getNextPrayer(at: entry.date, prayers: entry.prayerTimes)
                
                // Next Prayer Name
                Text(nextPrayer?.name ?? "Prayer")
                    .font(.system(size: 16, weight: .semibold))
                    .foregroundColor(.white)
                
                // Next Prayer Time
                Text(nextPrayer?.timeText ?? "--:--")
                    .font(.system(size: 26, weight: .bold)) // Large
                    .foregroundColor(.white)
                
                // Location
                Text(entry.location)
                    .font(.system(size: 12))
                    .foregroundColor(.white.opacity(0.6))
                    .lineLimit(1)
            }
            .frame(width: 90)
            
            // Right: Info & Progress
        }
        .padding(16)
        .widgetBackground(AnyView(Color(red: 0.05, green: 0.1, blue: 0.15)))
    }
    
    @ViewBuilder
    func makeGridRow(idx1: Int, idx2: Int) -> some View {
        HStack(spacing: 12) {
            if idx1 < entry.prayerTimes.count {
                prayerItemView(index: idx1)
            }
            if idx2 < entry.prayerTimes.count {
                prayerItemView(index: idx2)
            }
        }
    }
    
    @ViewBuilder
    func prayerItemView(index: Int) -> some View {
        let item = entry.prayerTimes[index]
        let isCurrent = WidgetHelpers.isCurrentPrayer(index: index, prayers: entry.prayerTimes, at: entry.date)
        
        HStack(spacing: 6) {
            Text(WidgetHelpers.getShortName(item.name))
                .font(.system(size: 14, weight: .bold))
                .foregroundColor(isCurrent ? .white : .white.opacity(0.8))
            
            Text(item.timeText)
                .font(.system(size: 14, weight: .bold, design: .monospaced))
                .foregroundColor(isCurrent ? .white : .white.opacity(0.8))
        }
        .padding(.vertical, 4)
        .padding(.horizontal, 6)
        .background(
            RoundedRectangle(cornerRadius: 6)
                .stroke(isCurrent ? Color.white : Color.clear, lineWidth: 1)
        )
    }
}

// MARK: - Lock Screen Grid Layout
struct GridAccessoryRectangularView: View {
    var entry: Provider.Entry
    
    // 2 Rows x 3 Columns Layout
    // Row 1: Fajr(0), Sunrise(1), Dhuhr(2)
    // Row 2: Asr(3), Maghrib(4), Isha(5)
    
    var body: some View {
        VStack(spacing: 2) {
             // Row 1
            HStack(spacing: 0) {
                prayerItemView(index: 0).frame(maxWidth: .infinity)
                prayerItemView(index: 1).frame(maxWidth: .infinity)
                prayerItemView(index: 2).frame(maxWidth: .infinity)
            }
            
            // Row 2
            HStack(spacing: 0) {
                prayerItemView(index: 3).frame(maxWidth: .infinity)
                prayerItemView(index: 4).frame(maxWidth: .infinity)
                prayerItemView(index: 5).frame(maxWidth: .infinity)
            }
        }
    }
    
    @ViewBuilder
    func prayerItemView(index: Int) -> some View {
        if index < entry.prayerTimes.count {
            let item = entry.prayerTimes[index]
            let isCurrent = WidgetHelpers.isCurrentPrayer(index: index, prayers: entry.prayerTimes, at: entry.date)
            
            VStack(spacing: 0) {
                Text(WidgetHelpers.getShortName(item.name))
                    .font(.system(size: 10, weight: .bold))
                    .foregroundColor(isCurrent ? .white : .white.opacity(0.7))
                    .textCase(.uppercase)
                
                Text(item.timeText)
                    .font(.system(size: 12, weight: .bold, design: .monospaced))
                    .foregroundColor(isCurrent ? .white : .white.opacity(0.9))
                    .minimumScaleFactor(0.8)
            }
            .padding(.vertical, 1)
            .frame(maxWidth: .infinity)
            .background(
                RoundedRectangle(cornerRadius: 4)
                    .stroke(isCurrent ? Color.white : Color.clear, lineWidth: 1)
            )
        } else {
            Spacer().frame(maxWidth: .infinity)
        }
    }
}


struct Prayer_Time_Grid_Widget: Widget {
    let kind: String = "Prayer_Time_Grid_Widget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: Provider()) { entry in
             GridWidgetEntryView(entry: entry)
        }
        .configurationDisplayName("Prayer Grid")
        .description("Detailed prayer grid with progress ring.")
        .supportedFamilies(supportedFamilies)
        .contentMarginsDisabled()
    }
    
    var supportedFamilies: [WidgetFamily] {
        if #available(iOS 16.0, *) {
            return [.systemMedium, .accessoryRectangular]
        } else {
            return [.systemMedium]
        }
    }
}

extension View {
    @ViewBuilder
    func widgetBackground(_ backgroundView: some View) -> some View {
        if #available(iOS 17.0, *) {
            self.containerBackground(for: .widget) {
                backgroundView
            }
        } else {
            self.background(backgroundView)
        }
    }
}

// MARK: - Next Prayer Widget Entry View
struct NextPrayerWidgetEntryView: View {
    var entry: Provider.Entry
    @Environment(\.widgetFamily) var family
    
    var body: some View {
        if #available(iOS 16.0, *) {
            switch family {
            case .accessoryRectangular:
                NextPrayerLockScreenView(entry: entry)
            default:
                SmallNextPrayerWidgetView(entry: entry)
                    .widgetBackground(AnyView(Color(red: 0.05, green: 0.1, blue: 0.15)))
            }
        } else {
            SmallNextPrayerWidgetView(entry: entry)
                .widgetBackground(AnyView(Color(red: 0.05, green: 0.1, blue: 0.15)))
        }
    }
}

struct NextPrayerLockScreenView: View {
    var entry: Provider.Entry
    
    var body: some View {
        VStack(alignment: .leading, spacing: 5) {
            let nextPrayer = WidgetHelpers.getNextPrayer(at: entry.date, prayers: entry.prayerTimes)
            let nextDate = WidgetHelpers.getNextPrayerDate(at: entry.date, prayers: entry.prayerTimes)
            
            HStack(alignment: .firstTextBaseline) {
                Text(nextPrayer?.name ?? "Prayer")
                    .font(.headline)
                    .bold()
                
                Spacer()
                
                HStack(spacing: 2) {
                    Image(systemName: "location.fill")
                        .font(.caption2)
                    Text(entry.location)
                        .font(.caption)
                        .lineLimit(1)
                }
            }
            
            // Time & Timer
            HStack(alignment: .firstTextBaseline) {
                Text(nextPrayer?.timeText ?? "--:--")
                    .font(.system(size: 36, weight: .bold, design: .rounded))
                    .monospacedDigit()
                    .minimumScaleFactor(0.6)
                
                Spacer()
                
                if let target = nextDate {
                     Text(target, style: .timer)
                        .font(.system(size: 15, weight: .semibold))
                        .monospacedDigit()
                        .multilineTextAlignment(.trailing)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

struct SmallNextPrayerWidgetView: View {
    var entry: Provider.Entry
    // Hardcoded family as .systemSmall since this view is only used there
    let family: WidgetFamily = .systemSmall

    // Colors matching original widget
    let accentGreen = Color(red: 111/255, green: 207/255, blue: 151/255) // #6FCF97
    let activeGreen = Color(red: 3/255, green: 158/255, blue: 140/255) // #039e8c (not used directly here but consistent)
    
    var body: some View {
         GeometryReader { geometry in
             let totalWidth = geometry.size.width
             let availableWidth = totalWidth - 32 // Padding horizontal 16*2
             
             VStack(alignment: .leading, spacing: 0) {
                 // MARK: Next Prayer Info
                 VStack(alignment: .leading, spacing: 0) {
                     let nextPrayer = WidgetHelpers.getNextPrayer(at: entry.date, prayers: entry.prayerTimes)
                     
                     // Header: Name - Hijri
                     HStack {
                         Text(nextPrayer?.name ?? "Loading")
                             .font(.system(size: 16, weight: .medium))
                             .foregroundColor(accentGreen)
                             .padding(.bottom, 2)
                         
                         if let hijri = entry.hijriDate {
                             Text("- \(hijri)")
                                 .font(.system(size: 16, weight: .medium))
                                 .foregroundColor(accentGreen)
                                 .padding(.bottom, 2)
                                 .lineLimit(1)
                         }
                     }
                     
                     // Dynamic Font Size Calculation (Same as original)
                     // Base divisor: 3.5 provides a safe ratio for 5 chars (00:00)
                     let fontSize = max(26, min(availableWidth / 3.5, 38))

                     // Time
                     Text(nextPrayer?.timeText ?? "--:--")
                         .font(.system(size: fontSize, weight: .semibold))
                         .monospacedDigit()
                         .foregroundColor(.white)
                         .padding(.bottom, 2)
                     
                     // Countdown Timer
                     if let targetDate = WidgetHelpers.getNextPrayerDate(at: entry.date, prayers: entry.prayerTimes) {
                         HStack(spacing: 0) {
                             Text("In ")
                             Text(targetDate, style: .timer)
                                 .multilineTextAlignment(.leading)
                         }
                         .font(.system(size: 11, weight: .medium))
                         .foregroundColor(.white.opacity(0.95))
                         .lineLimit(1)
                         .minimumScaleFactor(0.8)
                         .monospacedDigit()
                     } else {
                        // Fallback/Loading
                         Text("Loading...")
                             .font(.system(size: 12))
                             .foregroundColor(.white)
                     }
                 }
                 
                 Spacer()
                 
                 // MARK: Location
                 VStack(alignment: .leading, spacing: 6) {
                     HStack(spacing: 4) {
                         Image(systemName: "location.fill")
                             .resizable()
                             .frame(width: 10, height: 10)
                             .foregroundColor(Color(white: 0.8))
                         
                         Text(entry.location)
                             .font(.system(size: 11, weight: .medium))
                             .foregroundColor(Color(white: 0.9))
                             .lineLimit(1)
                     }
                 }
             }
             .frame(maxWidth: .infinity, alignment: .leading)
             .padding(.horizontal, 16)
             .padding(.top, 14)
             .padding(.bottom, 14)
         }
    }
}

struct Next_Prayer_Widget: Widget {
    let kind: String = "Next_Prayer_Widget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: Provider()) { entry in
            NextPrayerWidgetEntryView(entry: entry)
        }
        .configurationDisplayName("Next Prayer Focus")
        .description("Shows the next prayer time and location.")
        .supportedFamilies(supportedFamilies)
        .contentMarginsDisabled()
    }
    
    var supportedFamilies: [WidgetFamily] {
        if #available(iOS 16.0, *) {
            return [.systemSmall, .accessoryRectangular]
        } else {
            return [.systemSmall]
        }
    }
}

// MARK: - Preview
struct Prayer_Time_Plus_Widget_Previews: PreviewProvider {
    static var previews: some View {
        Group {
            Prayer_Time_Plus_WidgetEntryView(entry: SimpleEntry(date: .now, prayerTimes: [
                WidgetPrayerItem(name: "Fajr", timeText: "04:30"),
                WidgetPrayerItem(name: "Sunrise", timeText: "06:00"),
                WidgetPrayerItem(name: "Dhuhr", timeText: "12:00"),
                WidgetPrayerItem(name: "Asr", timeText: "15:30"),
                WidgetPrayerItem(name: "Maghrib", timeText: "18:15"),
                WidgetPrayerItem(name: "Isha", timeText: "19:30")
            ], hijriDate: "1 Jan 2026", location: "Bandung"))
            .previewContext(WidgetPreviewContext(family: .systemMedium))
            .previewDisplayName("Classic Medium")
            
            MediumGridWidgetView(entry: SimpleEntry(date: .now, prayerTimes: [
                WidgetPrayerItem(name: "Fajr", timeText: "04:30"),
                WidgetPrayerItem(name: "Sunrise", timeText: "06:00"),
                WidgetPrayerItem(name: "Dhuhr", timeText: "12:00"),
                WidgetPrayerItem(name: "Asr", timeText: "15:30"),
                WidgetPrayerItem(name: "Maghrib", timeText: "18:15"),
                WidgetPrayerItem(name: "Isha", timeText: "19:30")
            ], hijriDate: "1 Jan 2026", location: "Bandung"))
            .previewContext(WidgetPreviewContext(family: .systemMedium))
            .previewDisplayName("Grid Medium")
        }
    }
}
