import SwiftUI
import UserNotifications

struct SettingsScreen: View {
    @ObservedObject var viewModel: PrayerViewModel
    
    var body: some View {
        NavigationView {
            ZStack {
                Color(hex: 0xFCFCFC).edgesIgnoringSafeArea(.all)
                
                VStack(spacing: 0) {
                    // Header with gradient extending under status bar
                    ZStack {
                        LinearGradient(
                            gradient: Gradient(colors: [.greenPrimary, .greenSecondary]),
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                        
                        VStack {
                            Spacer().frame(height: 50) // Status bar padding
                            
                            Text("Settings")
                                .font(.headline)
                                .foregroundColor(.white)
                                .padding(.bottom, 10)
                        }
                    }
                    .frame(height: 100)
                    
                    ScrollView {
                        VStack(spacing: 16) {
                            // Location Settings
                            NavigationLink(destination: LocationSettingsView(viewModel: viewModel)) {
                                SettingsMenuRow(
                                    icon: "location.fill",
                                    title: "Location",
                                    subtitle: viewModel.locationText
                                )
                            }
                            
                            // Calculation Method
                            NavigationLink(destination: CalculationMethodSettingsView(viewModel: viewModel)) {
                                SettingsMenuRow(
                                    icon: "function",
                                    title: "Calculation Method",
                                    subtitle: viewModel.calculationMethodName
                                )
                            }
                            
                            // Notifications
                            NavigationLink(destination: NotificationSettingsView(viewModel: viewModel)) {
                                SettingsMenuRow(
                                    icon: "bell.fill",
                                    title: "Prayer Notifications",
                                    subtitle: "Manage alerts & sounds"
                                )
                            }
                            
                            // Prayer Time Corrections
                            NavigationLink(destination: PrayerCorrectionsView(viewModel: viewModel)) {
                                SettingsMenuRow(
                                    icon: "clock.arrow.circlepath",
                                    title: "Prayer Time Corrections",
                                    subtitle: "Adjust prayer times"
                                )
                            }
                            
                            // Prayer Tracker Toggle
                            PrayerTrackerToggleRow(viewModel: viewModel)
                            
                            // Features Section
                            VStack(alignment: .leading, spacing: 8) {
                                Text("Experimental Features")
                                    .font(.caption)
                                    .fontWeight(.bold)
                                    .foregroundColor(.greenPrimary)
                                    .padding(.horizontal, 16)
                                    .padding(.top, 8)
                                
                                QuranToggleRow(viewModel: viewModel)
                            }

                            // Support
                            NavigationLink(destination: TipJarView()) {
                                SettingsMenuRow(
                                    icon: "heart.fill",
                                    title: "Support the App",
                                    subtitle: "Leave a tip to keep it free"
                                )
                            }
                        }
                        .padding(20)
                        .padding(.top, 10)
                    }
                }
                .edgesIgnoringSafeArea(.top)
            }
            .navigationBarHidden(true)
        }
        .navigationViewStyle(StackNavigationViewStyle())
    }
}

// MARK: - Menu Row Component
struct SettingsMenuRow: View {
    let icon: String
    let title: String
    let subtitle: String
    
    var body: some View {
        HStack(spacing: 16) {
            Image(systemName: icon)
                .font(.system(size: 20))
                .foregroundColor(.greenPrimary)
                .frame(width: 32, height: 32)
            
            VStack(alignment: .leading, spacing: 4) {
                Text(title)
                    .font(.system(size: 16, weight: .medium))
                    .foregroundColor(.primary)
                
                Text(subtitle)
                    .font(.caption)
                    .foregroundColor(.gray)
                    .lineLimit(1)
            }
            
            Spacer()
            
            Image(systemName: "chevron.right")
                .font(.system(size: 14, weight: .semibold))
                .foregroundColor(.gray)
        }
        .padding(16)
        .background(Color.white)
        .cornerRadius(16)
        .shadow(color: Color.black.opacity(0.05), radius: 10, x: 0, y: 2)
    }
}

// MARK: - Prayer Tracker Toggle Row
struct PrayerTrackerToggleRow: View {
    @ObservedObject var viewModel: PrayerViewModel
    
    var body: some View {
        HStack(spacing: 16) {
            Image(systemName: "checkmark.circle.fill")
                .font(.system(size: 20))
                .foregroundColor(.greenPrimary)
                .frame(width: 32, height: 32)
            
            VStack(alignment: .leading, spacing: 4) {
                Text("Prayer Tracker")
                    .font(.system(size: 16, weight: .medium))
                    .foregroundColor(.primary)
                
                Text("Enable daily prayer logging and progress tracking")
                    .font(.caption)
                    .foregroundColor(.gray)
                    .lineLimit(2)
            }
            
            Spacer()
            
            Toggle("", isOn: Binding(
                get: { viewModel.isPrayerTrackerEnabled },
                set: { newValue in
                    viewModel.togglePrayerTracker(enabled: newValue)
                }
            ))
            .labelsHidden()
            .tint(.greenPrimary)
        }
        .padding(16)
        .background(Color.white)
        .cornerRadius(16)
        .shadow(color: Color.black.opacity(0.05), radius: 10, x: 0, y: 2)
    }
}

// MARK: - Quran Toggle Row
struct QuranToggleRow: View {
    @ObservedObject var viewModel: PrayerViewModel
    
    var body: some View {
        HStack(spacing: 16) {
            Image(systemName: "book.fill")
                .font(.system(size: 20))
                .foregroundColor(.greenPrimary)
                .frame(width: 32, height: 32)
            
            VStack(alignment: .leading, spacing: 4) {
                Text("Al-Quran")
                    .font(.system(size: 16, weight: .medium))
                    .foregroundColor(.primary)
                
                Text("Enable Quran reading feature")
                    .font(.caption)
                    .foregroundColor(.gray)
                    .lineLimit(2)
            }
            
            Spacer()
            
            Toggle("", isOn: Binding(
                get: { viewModel.isQuranEnabled },
                set: { newValue in
                    viewModel.toggleQuran(enabled: newValue)
                }
            ))
            .labelsHidden()
            .tint(.greenPrimary)
        }
        .padding(16)
        .background(Color.white)
        .cornerRadius(16)
        .shadow(color: Color.black.opacity(0.05), radius: 10, x: 0, y: 2)
    }
}
