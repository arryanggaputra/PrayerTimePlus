import SwiftUI

struct ContentView: View {
    @StateObject private var viewModel = PrayerViewModel()
    @State private var selectedTab: Int = 0 // 0: Home, 1: Qibla, 2: Settings
    @Environment(\.scenePhase) var scenePhase
    
    var body: some View {
        Group {
            if viewModel.isLocationDenied {
                LocationDeniedView(viewModel: viewModel)
            } else {
                TabView(selection: $selectedTab) {
                    NavigationView {
                        PrayerHomeScreen(viewModel: viewModel)
                            .navigationBarHidden(true)
                    }
                    .navigationViewStyle(StackNavigationViewStyle())
                    .tabItem {
                        Label("Prayer Times", systemImage: "clock")
                    }
                    .tag(0)
                    
                    QiblaScreen(viewModel: viewModel)
                        .tabItem {
                            Label("Qibla", systemImage: "safari")
                        }
                        .tag(1)
                    
                    if viewModel.isQuranEnabled {
                        QuranScreen()
                            .tabItem {
                                Label("Quran", systemImage: "book")
                            }
                            .tag(2)
                    }
                    
                    // Tracker Tab (only when Prayer Tracker is enabled)
                    if viewModel.isPrayerTrackerEnabled {
                        TrackerScreen(viewModel: viewModel)
                            .tabItem {
                                Label("Tracker", systemImage: "chart.bar.fill")
                            }
                            .tag(viewModel.isQuranEnabled ? 3 : 2)
                    }
                    
                    SettingsScreen(viewModel: viewModel)
                        .tabItem {
                            Label("Settings", systemImage: "gearshape")
                        }
                        .tag(viewModel.isPrayerTrackerEnabled ? (viewModel.isQuranEnabled ? 4 : 3) : (viewModel.isQuranEnabled ? 3 : 2))
                }
                .accentColor(.greenPrimary)
            }
        }
        .preferredColorScheme(.light)
        .onChange(of: scenePhase) { newPhase in
            if newPhase == .active {
                print("App became active, refreshing data...")
                if PrayerPreferences.useGps() {
                    viewModel.requestLocationUpdate()
                } else {
                    viewModel.fetchPrayers()
                }
            }
        }
    }
}
