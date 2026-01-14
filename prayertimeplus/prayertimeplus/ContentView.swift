import SwiftUI

struct ContentView: View {
    @StateObject private var viewModel = PrayerViewModel()
    
    var body: some View {
        Group {
            if viewModel.isLocationDenied {
                LocationDeniedView(viewModel: viewModel)
            } else {
                TabView {
                    PrayerHomeScreen(viewModel: viewModel)
                        .tabItem {
                            Label("Prayer Times", systemImage: "clock")
                        }
                    
                    QiblaScreen(viewModel: viewModel)
                        .tabItem {
                            Label("Qibla", systemImage: "safari")
                        }
                    
                    SettingsScreen(viewModel: viewModel)
                        .tabItem {
                            Label("Settings", systemImage: "gearshape")
                        }
                }
                .accentColor(.greenPrimary)
            }
        }
        .preferredColorScheme(.light)
    }
}
