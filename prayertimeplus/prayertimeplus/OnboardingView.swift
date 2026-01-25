import SwiftUI
import CoreLocation
import Combine

struct OnboardingView: View {
    @State private var currentPage = 0
    @State private var locationGranted = false
    @State private var selectedMethod = PrayerPreferences.getCalculationMethod()
    @Environment(\.colorScheme) var colorScheme
    
    var onFinish: () -> Unit
    
    // Typealias for void closure mainly for consistency
    typealias Unit = Void

    var body: some View {
        ZStack {
            // Background
            Color(UIColor.systemBackground).ignoresSafeArea()
            
            // Content
            Group {
                if currentPage == 0 {
                    WelcomePage(onNext: { withAnimation { currentPage = 1 } })
                        .transition(.asymmetric(insertion: .move(edge: .trailing), removal: .move(edge: .leading)))
                } else if currentPage == 1 {
                    LocationPermissionPage(
                        onNext: { withAnimation { currentPage = 2 } },
                        onBack: { withAnimation { currentPage = 0 } }
                    )
                    .transition(.asymmetric(insertion: .move(edge: .trailing), removal: .move(edge: .leading)))
                } else if currentPage == 2 {
                    CalculationMethodPage(
                        selectedMethod: $selectedMethod,
                        onBack: { withAnimation { currentPage = 1 } },
                        onFinish: {
                            PrayerPreferences.saveOnboardingCompleted(true)
                            onFinish()
                        }
                    )
                    .transition(.asymmetric(insertion: .move(edge: .trailing), removal: .move(edge: .leading)))
                }
            }
        }
    }
}

struct WelcomePage: View {
    var onNext: () -> Void
    
    var body: some View {
        VStack(spacing: 20) {
            Spacer()
            
            // App Logo
            Image("ic_launcher") // Assuming asset name, or usage system image if missing. Will usage "AppIcon" or placeholder if needed.
                .resizable()
                .scaledToFit()
                .frame(width: 120, height: 120)
                .cornerRadius(24) // iOS icon style
                .shadow(radius: 4)
            
            Spacer().frame(height: 20)
            
            Text("Prayer Time Plus")
                .font(.largeTitle)
                .fontWeight(.bold)
            
            Text("Accurate prayer times, wherever you are.\nBeautifully designed for your peace of mind.")
                .multilineTextAlignment(.center)
                .font(.body)
                .foregroundColor(.gray)
                .padding(.horizontal)
            
            Spacer()
            
            Button(action: onNext) {
                Text("Get Started")
                    .font(.headline)
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .frame(height: 50)
                    .background(
                        LinearGradient(
                            gradient: Gradient(colors: [.greenPrimary, .greenSecondary]),
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                    ) // Using app theme gradient
                    .cornerRadius(12)
            }
            .padding(.horizontal, 30)
            .padding(.bottom, 20)
        }
        .padding()
    }
}

struct LocationPermissionPage: View {
    var onNext: () -> Void
    var onBack: () -> Void
    @StateObject private var locationManager = LocationManagerDelegate()
    
    var body: some View {
        VStack(spacing: 20) {
            // Back Button
            HStack {
                Button(action: onBack) {
                    Image(systemName: "chevron.left")
                        .foregroundColor(.gray)
                        .padding()
                }
                Spacer()
            }
            
            Spacer()
            
            Image(systemName: "location.circle.fill")
                .resizable()
                .scaledToFit()
                .frame(width: 100, height: 100)
                .foregroundColor(.greenPrimary)
            
            Text("Enable Location")
                .font(.title2)
                .fontWeight(.bold)
            
            Text("To provide accurate prayer times for your exact position, we need access to your location.")
                .multilineTextAlignment(.center)
                .font(.body)
                .foregroundColor(.gray)
                .padding(.horizontal)
            
            Spacer()
            
            Button(action: {
                locationManager.requestLocation()
            }) {
                Text("Enable Location Access")
                    .font(.headline)
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .frame(height: 50)
                    .background(
                        LinearGradient(
                            gradient: Gradient(colors: [.greenPrimary, .greenSecondary]),
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                    )
                    .cornerRadius(12)
            }
            .padding(.horizontal, 30)
            .onChange(of: locationManager.authorizationStatus) { status in
                if status == .authorizedWhenInUse || status == .authorizedAlways {
                    PrayerPreferences.saveLocation(city: "Locating...", country: "", timeZoneIdentifier: TimeZone.current.identifier)
                    onNext()
                }
            }
            .onAppear {
                // Check immediate status in case already granted
                let status = locationManager.authorizationStatus
                if status == .authorizedWhenInUse || status == .authorizedAlways {
                    PrayerPreferences.saveLocation(city: "Locating...", country: "", timeZoneIdentifier: TimeZone.current.identifier)
                    onNext()
                }
            }
            
            Button(action: onNext) {
                Text("Enter Location Manually")
                    .font(.subheadline)
                    .foregroundColor(.gray)
            }
            .padding(.bottom, 20)
        }
    }
}

class LocationManagerDelegate: NSObject, ObservableObject, CLLocationManagerDelegate {
    private let locationManager = CLLocationManager()
    @Published var authorizationStatus: CLAuthorizationStatus
    
    override init() {
        self.authorizationStatus = locationManager.authorizationStatus
        super.init()
        locationManager.delegate = self
    }
    
    func requestLocation() {
        locationManager.requestWhenInUseAuthorization()
    }
    
    func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        DispatchQueue.main.async {
            self.authorizationStatus = manager.authorizationStatus
        }
    }
}

struct CalculationMethodPage: View {
    @Binding var selectedMethod: String
    var onBack: () -> Void
    var onFinish: () -> Void
    
    // Usage all cases from the shared enum
    let methods = CalculationMethod.allCases
    
    var body: some View {
        VStack(spacing: 0) {
             HStack {
                Button(action: onBack) {
                    Image(systemName: "chevron.left")
                        .foregroundColor(.gray)
                        .padding()
                }
                Spacer()
            }
            
            Text("Calculation Method")
                .font(.title2)
                .fontWeight(.bold)
                .padding(.top, 10)
            
            Text("Select the convention used in your region.")
                .font(.subheadline)
                .foregroundColor(.gray)
                .padding(.bottom, 20)
            
            List {
                ForEach(methods, id: \.self) { method in
                    Button(action: {
                        selectedMethod = method.rawValue
                        PrayerPreferences.saveCalculationMethod(method.rawValue)
                    }) {
                        HStack {
                            VStack(alignment: .leading) {
                                Text(method.rawValue)
                                    .font(.body)
                                    .foregroundColor(.primary)
                                Text(method.displayName)
                                    .font(.caption)
                                    .foregroundColor(.gray)
                            }
                            Spacer()
                            if selectedMethod == method.rawValue {
                                Image(systemName: "checkmark")
                                    .foregroundColor(.greenPrimary)
                            }
                        }
                    }
                }
            }
            .listStyle(.plain)
            
            Button(action: onFinish) {
                Text("Complete Setup")
                    .font(.headline)
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .frame(height: 50)
                    .background(
                        LinearGradient(
                            gradient: Gradient(colors: [.greenPrimary, .greenSecondary]),
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                    )
                    .cornerRadius(12)
            }
            .padding(30)
        }
    }
}
