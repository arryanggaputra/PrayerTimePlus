import SwiftUI

struct TrackerScreen: View {
    @ObservedObject var viewModel: PrayerViewModel
    
    var body: some View {
        NavigationView {
            ZStack {
                Color(hex: 0xFCFCFC).edgesIgnoringSafeArea(.all)
                
                ScrollView {
                    VStack(spacing: 24) {
                        // Streak Card (Duolingo-style)
                        StreakCard(viewModel: viewModel)
                        
                        // Today's Progress
                        TodayProgressCard(viewModel: viewModel)
                        
                        // Calendar View
                        MonthlyCalendarView(viewModel: viewModel)
                        
                        // Statistics
                        StatisticsCard(viewModel: viewModel)
                    }
                    .padding(20)
                }
            }
            .navigationTitle("Prayer Tracker")
            .navigationBarTitleDisplayMode(.inline)
        }
        .navigationViewStyle(StackNavigationViewStyle())
    }
}

// MARK: - Streak Card (Duolingo-style)
struct StreakCard: View {
    @ObservedObject var viewModel: PrayerViewModel
    
    var currentStreak: Int {
        viewModel.getCurrentStreak()
    }
    
    var body: some View {
        VStack(spacing: 16) {
            // Flame Icon
            Image(systemName: "flame.fill")
                .font(.system(size: 60))
                .foregroundColor(.orange)
                .shadow(color: .orange.opacity(0.3), radius: 10, x: 0, y: 5)
            
            // Streak Number
            Text("\(currentStreak)")
                .font(.system(size: 48, weight: .bold, design: .rounded))
                .foregroundColor(.primary)
            
            // Streak Label
            Text(currentStreak == 1 ? "day streak" : "day streak")
                .font(.title3)
                .foregroundColor(.gray)
            
            // Motivational Message
            Text(getMotivationalMessage(streak: currentStreak))
                .font(.caption)
                .foregroundColor(.gray)
                .multilineTextAlignment(.center)
                .padding(.horizontal)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 32)
        .background(
            LinearGradient(
                gradient: Gradient(colors: [
                    Color.orange.opacity(0.1),
                    Color.red.opacity(0.05)
                ]),
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
        )
        .cornerRadius(20)
        .overlay(
            RoundedRectangle(cornerRadius: 20)
                .stroke(Color.orange.opacity(0.3), lineWidth: 2)
        )
    }
    
    func getMotivationalMessage(streak: Int) -> String {
        switch streak {
        case 0:
            return "Start your journey today! 🌟"
        case 1:
            return "Great start! Keep it going! 💪"
        case 2...6:
            return "You're building a habit! 🚀"
        case 7:
            return "One week strong! Amazing! 🎉"
        case 8...13:
            return "You're on fire! Keep going! 🔥"
        case 14:
            return "Two weeks! Incredible dedication! ⭐"
        case 15...29:
            return "Unstoppable! You're doing great! 💎"
        case 30:
            return "30 days! You're a champion! 👑"
        default:
            return "Legendary streak! MashAllah! 🌙"
        }
    }
}

// MARK: - Today's Progress Card
struct TodayProgressCard: View {
    @ObservedObject var viewModel: PrayerViewModel
    
    var completionCount: Int {
        viewModel.getDailyCompletionCount()
    }
    
    var totalPrayers: Int {
        viewModel.prayers.filter { $0.name.lowercased() != "sunrise" }.count
    }
    
    var progress: Double {
        guard totalPrayers > 0 else { return 0 }
        return Double(completionCount) / Double(totalPrayers)
    }
    
    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("Today's Progress")
                .font(.headline)
                .foregroundColor(.primary)
            
            // Progress Bar
            VStack(spacing: 8) {
                HStack {
                    Text("\(completionCount)/\(totalPrayers) prayers")
                        .font(.subheadline)
                        .foregroundColor(.gray)
                    
                    Spacer()
                    
                    Text("\(Int(progress * 100))%")
                        .font(.subheadline)
                        .fontWeight(.bold)
                        .foregroundColor(.greenPrimary)
                }
                
                GeometryReader { geometry in
                    ZStack(alignment: .leading) {
                        // Background
                        RoundedRectangle(cornerRadius: 10)
                            .fill(Color.gray.opacity(0.2))
                            .frame(height: 12)
                        
                        // Progress
                        RoundedRectangle(cornerRadius: 10)
                            .fill(
                                LinearGradient(
                                    gradient: Gradient(colors: [.greenPrimary, .greenSecondary]),
                                    startPoint: .leading,
                                    endPoint: .trailing
                                )
                            )
                            .frame(width: geometry.size.width * progress, height: 12)
                            .animation(.spring(), value: progress)
                    }
                }
                .frame(height: 12)
            }
            
            // Prayer Checkboxes
            VStack(spacing: 8) {
                ForEach(viewModel.prayers.filter { $0.name.lowercased() != "sunrise" }, id: \.id) { prayer in
                    HStack {
                        Image(systemName: (viewModel.prayerCompletions[prayer.name] ?? false) ? "checkmark.circle.fill" : "circle")
                            .foregroundColor((viewModel.prayerCompletions[prayer.name] ?? false) ? .greenPrimary : .gray.opacity(0.3))
                        
                        Text(prayer.name)
                            .font(.subheadline)
                            .foregroundColor(.primary)
                        
                        Spacer()
                        
                        Text(prayer.timeText)
                            .font(.caption)
                            .foregroundColor(.gray)
                    }
                }
            }
        }
        .padding(20)
        .background(Color.white)
        .cornerRadius(16)
        .shadow(color: Color.black.opacity(0.05), radius: 10, x: 0, y: 2)
    }
}

// MARK: - Monthly Calendar View
struct MonthlyCalendarView: View {
    @ObservedObject var viewModel: PrayerViewModel
    
    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("This Month")
                .font(.headline)
                .foregroundColor(.primary)
            
            // Calendar Grid (simplified - showing last 30 days)
            LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 7), spacing: 12) {
                ForEach(0..<30, id: \.self) { dayOffset in
                    let date = Calendar.current.date(byAdding: .day, value: -dayOffset, to: Date()) ?? Date()
                   // Prayer Tracking
                    let completionCount = viewModel.prayerLogManager.getCompletionCount(date: date)
                    let totalPrayers = 5 // Fajr, Dhuhr, Asr, Maghrib, Isha
                    
                    CalendarDayCell(
                        day: Calendar.current.component(.day, from: date),
                        completionCount: completionCount,
                        totalPrayers: totalPrayers,
                        isToday: Calendar.current.isDateInToday(date)
                    )
                }
            }
        }
        .padding(20)
        .background(Color.white)
        .cornerRadius(16)
        .shadow(color: Color.black.opacity(0.05), radius: 10, x: 0, y: 2)
    }
}

struct CalendarDayCell: View {
    let day: Int
    let completionCount: Int
    let totalPrayers: Int
    let isToday: Bool
    
    var completionLevel: Double {
        guard totalPrayers > 0 else { return 0 }
        return Double(completionCount) / Double(totalPrayers)
    }
    
    var dotColor: Color {
        if completionCount == 0 {
            return .gray.opacity(0.2)
        } else if completionLevel >= 1.0 {
            return .greenPrimary
        } else if completionLevel >= 0.6 {
            return .yellow
        } else {
            return .orange.opacity(0.5)
        }
    }
    
    var body: some View {
        VStack(spacing: 4) {
            Text("\(day)")
                .font(.caption2)
                .foregroundColor(isToday ? .greenPrimary : .gray)
                .fontWeight(isToday ? .bold : .regular)
            
            Circle()
                .fill(dotColor)
                .frame(width: 8, height: 8)
        }
        .frame(width: 40, height: 40)
        .background(isToday ? Color.greenPrimary.opacity(0.1) : Color.clear)
        .cornerRadius(8)
    }
}

// MARK: - Statistics Card
struct StatisticsCard: View {
    @ObservedObject var viewModel: PrayerViewModel
    
    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("Statistics")
                .font(.headline)
                .foregroundColor(.primary)
            
            VStack(spacing: 12) {
                StatRow(
                    icon: "flame.fill",
                    label: "Current Streak",
                    value: "\(viewModel.getCurrentStreak()) days",
                    color: .orange
                )
                
                StatRow(
                    icon: "star.fill",
                    label: "Best Streak",
                    value: "\(viewModel.getBestStreak()) days",
                    color: .yellow
                )
                
                StatRow(
                    icon: "checkmark.circle.fill",
                    label: "Total Completions",
                    value: "\(viewModel.getTotalCompletions())",
                    color: .greenPrimary
                )
                
                StatRow(
                    icon: "calendar.badge.clock",
                    label: "Perfect Days",
                    value: "\(viewModel.getPerfectDays())",
                    color: .blue
                )
            }
        }
        .padding(20)
        .background(Color.white)
        .cornerRadius(16)
        .shadow(color: Color.black.opacity(0.05), radius: 10, x: 0, y: 2)
    }
}

struct StatRow: View {
    let icon: String
    let label: String
    let value: String
    let color: Color
    
    var body: some View {
        HStack {
            Image(systemName: icon)
                .foregroundColor(color)
                .frame(width: 24)
            
            Text(label)
                .font(.subheadline)
                .foregroundColor(.gray)
            
            Spacer()
            
            Text(value)
                .font(.subheadline)
                .fontWeight(.bold)
                .foregroundColor(.primary)
        }
    }
}
