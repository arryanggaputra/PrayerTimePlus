import SwiftUI

struct ContentView: View {
    @StateObject private var viewModel = PrayerViewModel()
    @State private var selectedTab: Int = 0 // 0: Home, 1: Qibla, 2: Settings
    
    var body: some View {
        Group {
            if viewModel.isLocationDenied {
                LocationDeniedView(viewModel: viewModel)
            } else {
                TabView(selection: $selectedTab) {
                    PrayerHomeScreen(viewModel: viewModel, onLocationTap: {
                        selectedTab = 2 // Switch to Settings
                    })
                        .tabItem {
                            Label("Prayer Times", systemImage: "clock")
                        }
                        .tag(0)
                    
                    QiblaScreen(viewModel: viewModel)
                        .tabItem {
                            Label("Qibla", systemImage: "safari")
                        }
                        .tag(1)
                    
                    SettingsScreen(viewModel: viewModel)
                        .tabItem {
                            Label("Settings", systemImage: "gearshape")
                        }
                        .tag(2)
                }
                .accentColor(.greenPrimary)
            }
        }
        .preferredColorScheme(.light)
    }
}
