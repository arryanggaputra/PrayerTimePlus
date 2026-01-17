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

        return Timeline(entries: entries, policy: .atEnd)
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
                            let isCurrent = isCurrentPrayer(index: index, prayers: entry.prayerTimes, at: entry.date)
                            
                            VStack(spacing: 0) {
                                Text(getShortName(item.name))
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
                    
                }
            }
        }
    }
 
     // MARK: - Subviews
     
     func nextPrayerView(availableWidth: CGFloat) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            let nextPrayer = getNextPrayer(at: entry.date, prayers: entry.prayerTimes)
            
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
            
            if let targetDate = getNextPrayerDate(at: entry.date, prayers: entry.prayerTimes) {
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
    

    
    func getNextPrayerDate(at date: Date, prayers: [WidgetPrayerItem]) -> Date? {
        let calendar = Calendar.current
        let currentMinutes = calendar.component(.hour, from: date) * 60 + calendar.component(.minute, from: date)
        
        // Find next prayer (today)
        if let next = prayers.first(where: { timeToMinutes($0.timeText) > currentMinutes }) {
            return createDate(from: next.timeText, baseDate: date)
        }
        
        // No more prayers today, find first prayer of tomorrow
        // In a real app with accurate dates, we might want to check the *next day's* specific times.
        // For this widget, reusing today's times for tomorrow is a reasonable fallback if next day data isn't readily passed.
        if let first = prayers.first {
            if let d = createDate(from: first.timeText, baseDate: date) {
                return calendar.date(byAdding: .day, value: 1, to: d)
            }
        }
        return nil
    }
    
    func createDate(from timeText: String, baseDate: Date) -> Date? {
        let parts = timeText.split(separator: ":")
        guard parts.count == 2,
              let h = Int(parts[0]),
              let m = Int(parts[1]) else { return nil }
        
        return Calendar.current.date(bySettingHour: h, minute: m, second: 0, of: baseDate)
    }
}

// MARK: - Widget Configuration
struct Prayer_Time_Plus_Widget: Widget {
    let kind: String = "Prayer_Time_Plus_Widget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: Provider()) { entry in
            Prayer_Time_Plus_WidgetEntryView(entry: entry)
                .widgetBackground(Prayer_Time_Plus_WidgetEntryView(entry: entry).backgroundGradient)
        }
        .configurationDisplayName("Prayer Times")
        .description("See upcoming prayer times and countdown.")
        .supportedFamilies([.systemSmall, .systemMedium])
        .contentMarginsDisabled()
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

// MARK: - Preview
struct Prayer_Time_Plus_Widget_Previews: PreviewProvider {
    static var previews: some View {
        Prayer_Time_Plus_WidgetEntryView(entry: SimpleEntry(date: .now, prayerTimes: [
            WidgetPrayerItem(name: "Fajr", timeText: "04:30"),
            WidgetPrayerItem(name: "Sunrise", timeText: "06:00"),
            WidgetPrayerItem(name: "Dhuhr", timeText: "12:00"),
            WidgetPrayerItem(name: "Asr", timeText: "15:30"),
            WidgetPrayerItem(name: "Maghrib", timeText: "18:15"),
            WidgetPrayerItem(name: "Isha", timeText: "19:30")
        ], hijriDate: "1 Jan 2026", location: "Bandung"))
        .previewContext(WidgetPreviewContext(family: .systemMedium))
    }
}
