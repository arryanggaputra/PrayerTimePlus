//
//  Prayer_Time_Plus_Widget.swift
//  Prayer Time Plus Widget
//
//  Created by Arryangga Putra on 07-01-2026.
//

import WidgetKit
import SwiftUI

// MARK: - Provider
struct Provider: AppIntentTimelineProvider {
    let service = WidgetAPIService()
    
    func placeholder(in context: Context) -> SimpleEntry {
        SimpleEntry(date: Date(), configuration: ConfigurationAppIntent(), prayerTimes: mockPrayerTimes(), hijriDate: "1 Rajab 1447 AH", location: "Jakarta")
    }

    func snapshot(for configuration: ConfigurationAppIntent, in context: Context) async -> SimpleEntry {
        // Return dummy data for snapshot/preview
        SimpleEntry(date: Date(), configuration: configuration, prayerTimes: mockPrayerTimes(), hijriDate: "1 Rajab 1447 AH", location: "Jakarta")
    }
    
    func timeline(for configuration: ConfigurationAppIntent, in context: Context) async -> Timeline<SimpleEntry> {
        var entries: [SimpleEntry] = []
        let currentDate = Date()
        
        // Fetch fresh data
        var prayerTimes: [WidgetPrayerItem] = []
        var hijriDate: String? = nil
        let locationInfo = service.getLocationInfo()
        let locationText = locationInfo.city
        
        do {
            prayerTimes = try await service.fetchTimings()
            hijriDate = try await service.fetchHijriDate()
        } catch {
            print("Widget fetch failed: \(error)")
        }
        
        // Create entries for the next few hours (e.g., every 15 mins to update countdown accurately)
        // Note: Realistically, iOS limits update frequency. We'll update every 15 mins.
        for minuteOffset in stride(from: 0, to: 60 * 4, by: 15) {
            let entryDate = Calendar.current.date(byAdding: .minute, value: minuteOffset, to: currentDate)!
            let entry = SimpleEntry(date: entryDate, configuration: configuration, prayerTimes: prayerTimes, hijriDate: hijriDate, location: locationText)
            entries.append(entry)
        }

        return Timeline(entries: entries, policy: .atEnd)
    }
    
    func mockPrayerTimes() -> [WidgetPrayerItem] {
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
    let configuration: ConfigurationAppIntent
    let prayerTimes: [WidgetPrayerItem]
    let hijriDate: String?
    let location: String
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
         VStack(spacing: 0) {
             // MARK: Top Section (Always Visible)
             if family == .systemSmall {
                 // SMALL WIDGET: Vertical Stack
                 VStack(alignment: .leading, spacing: 0) {
                     nextPrayerView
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
                     nextPrayerView
                     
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
                         let isCurrent = isCurrentPrayer(index: index, prayers: entry.prayerTimes, at: entry.date)
                         
                         VStack(spacing: 5) {
                             Text(getShortName(item.name))
                                 .font(.system(size: 11, weight: .bold))
                                 .foregroundColor(isCurrent ? .white : inactiveText)
                                 .textCase(.uppercase)
                             
                             Text(item.timeText)
                                 .font(.system(size: 12, weight: .semibold)) // Clearer numbers
                                 .foregroundColor(isCurrent ? .white : inactiveText)
                         }
                         .frame(maxWidth: .infinity, maxHeight: .infinity)
                         .background(isCurrent ? activeGreen : Color.black.opacity(0.15)) // Slight dark tint for others?
                         .overlay(
                             // Right border separator except for last item
                             Group {
                                 if index < 5 && !isCurrent && !isNextIsCurrent(index: index, prayers: entry.prayerTimes, at: entry.date) {
                                      Rectangle()
                                         .fill(Color.white.opacity(0.05))
                                         .frame(width: 1)
                                         .frame(maxHeight: .infinity, alignment: .trailing)
                                 }
                             }, alignment: .trailing
                         )
                     }
                 }
                 // Allow this to take up remaining space, but give it a minimum "hefty" feel
                 .frame(minHeight: 60)
             } 
         }
     }
 
     // MARK: - Subviews
     
     var nextPrayerView: some View {
         VStack(alignment: .leading, spacing: 0) {
             let nextPrayer = getNextPrayer(at: entry.date, prayers: entry.prayerTimes)
             
             HStack {
                 Text(nextPrayer?.name ?? "Loading")
                     .font(.system(size: 12, weight: .medium)) // Larger
                     .foregroundColor(accentGreen)
                     .padding(.bottom, 2)
                 
                 if let hijri = entry.hijriDate {
                     Text("- \(hijri)")
                         .font(.system(size: 12, weight: .medium))
                         .foregroundColor(accentGreen)
                         .padding(.bottom, 2)
                         .lineLimit(1)
                         .minimumScaleFactor(0.8)
                 }
             }
             
             Text(nextPrayer?.timeText ?? "--:--")
                 .font(.system(size: family == .systemSmall ? 34 : 46, weight: .semibold)) // Optimized for Small
                 .foregroundColor(.white)
                 .padding(.bottom, 4)
                 .minimumScaleFactor(0.8)
             
             if let next = nextPrayer {
                 Text(getCountdown(to: next.timeText, targetName: next.name, currentDate: entry.date))
                     .font(.system(size: family == .systemSmall ? 11 : 13, weight: .medium))
                     .foregroundColor(.white.opacity(0.95))
                     .lineLimit(1) // Prevent wrapping
                     .minimumScaleFactor(0.9)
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
    
    // MARK: - Helpers
    
    func isNextIsCurrent(index: Int, prayers: [WidgetPrayerItem], at date: Date) -> Bool {
        return isCurrentPrayer(index: index + 1, prayers: prayers, at: date)
    }
    
    func getShortName(_ name: String) -> String {
        switch name {
        case "Fajr": return "FAJ"
        case "Sunrise": return "SUN"
        case "Dhuhr": return "DHU"
        case "Asr": return "ASR"
        case "Maghrib": return "MAG"
        case "Isha": return "ISH"
        default: return name.prefix(3).uppercased()
        }
    }
    
    func timeToMinutes(_ time: String) -> Int {
        let parts = time.split(separator: ":")
        guard parts.count == 2,
              let h = Int(parts[0]),
              let m = Int(parts[1]) else { return 0 }
        return h * 60 + m
    }
    
    func getNextPrayer(at date: Date, prayers: [WidgetPrayerItem]) -> WidgetPrayerItem? {
        let calendar = Calendar.current
        let currentMinutes = calendar.component(.hour, from: date) * 60 + calendar.component(.minute, from: date)
        
        if let next = prayers.first(where: { timeToMinutes($0.timeText) > currentMinutes }) {
            return next
        }
        return prayers.first
    }
    
    func isCurrentPrayer(index: Int, prayers: [WidgetPrayerItem], at date: Date) -> Bool {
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
    
    func getCountdown(to targetTime: String, targetName: String, currentDate: Date) -> String {
        let calendar = Calendar.current
        let currentMinutes = calendar.component(.hour, from: currentDate) * 60 + calendar.component(.minute, from: currentDate)
        let targetMinutes = timeToMinutes(targetTime)
        
        var diff = targetMinutes - currentMinutes
        if diff < 0 {
            diff += 24 * 60
        }
        
        let hrs = diff / 60
        let mins = diff % 60
        
        if hrs > 0 {
            return "In \(hrs) hrs, \(mins) min"
        } else {
            return "In \(mins) min"
        }
    }
}

// MARK: - Widget Configuration
struct Prayer_Time_Plus_Widget: Widget {
    let kind: String = "Prayer_Time_Plus_Widget"

    var body: some WidgetConfiguration {
        AppIntentConfiguration(kind: kind, intent: ConfigurationAppIntent.self, provider: Provider()) { entry in
            Prayer_Time_Plus_WidgetEntryView(entry: entry)
                .containerBackground(for: .widget) {
                    Prayer_Time_Plus_WidgetEntryView(entry: entry).backgroundGradient
                }
        }
        .configurationDisplayName("Prayer Times")
        .description("See upcoming prayer times and countdown.")
        .supportedFamilies([.systemSmall, .systemMedium]) // Medium fits this layout best
        .contentMarginsDisabled() // Important: Disable default margins
    }
}

// MARK: - Preview
#Preview(as: .systemMedium) {
    Prayer_Time_Plus_Widget()
} timeline: {
    SimpleEntry(date: .now, configuration: ConfigurationAppIntent(), prayerTimes: [
        WidgetPrayerItem(name: "Fajr", timeText: "04:30"),
        WidgetPrayerItem(name: "Sunrise", timeText: "06:00"),
        WidgetPrayerItem(name: "Dhuhr", timeText: "12:00"),
        WidgetPrayerItem(name: "Asr", timeText: "15:30"),
        WidgetPrayerItem(name: "Maghrib", timeText: "18:15"),
        WidgetPrayerItem(name: "Isha", timeText: "19:30")
    ], hijriDate: "1 Jan 2026", location: "Bandung")
}
