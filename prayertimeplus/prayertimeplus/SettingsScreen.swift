import SwiftUI
import UserNotifications

struct SettingsScreen: View {
    @ObservedObject var viewModel: PrayerViewModel
    let prayerNames = ["Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"]
    @State private var isNotificationPermissionGranted: Bool = true
    @State private var showingManualLocation = false
    
    var body: some View {
        ZStack {
            Color(hex: 0xFCFCFC).edgesIgnoringSafeArea(.all)
            
            VStack(spacing: 0) {
                // Header
                ZStack {
                    LinearGradient(
                        gradient: Gradient(colors: [.greenPrimary, .greenSecondary]),
                        startPoint: .leading,
                        endPoint: .trailing
                    )
                    
                    Text("Settings")
                        .font(.headline)
                        .foregroundColor(.white)
                }
                .frame(height: 60)
                
                ScrollView {
                    VStack(alignment: .leading, spacing: 20) {
                        
                        // Location Section
                        Text("Location")
                            .font(.title3)
                            .fontWeight(.bold)
                            .padding(.top, 10)
                            .padding(.horizontal, 20)
                        
                        VStack(spacing: 0) {
                            // Current Location Display
                            HStack {
                                VStack(alignment: .leading) {
                                    Text("Current Location")
                                        .font(.system(size: 16, weight: .medium))
                                        .foregroundColor(.primary)
                                    
                                    Text(viewModel.locationText)
                                        .font(.caption)
                                        .foregroundColor(.greenPrimary)
                                }
                                Spacer()
                                Image(systemName: "mappin.and.ellipse")
                                    .foregroundColor(.greenPrimary)
                            }
                            .padding(16)
                            
                            Divider().padding(.leading, 16)
                            
                            // Use GPS Toggle
                            HStack {
                                Text("Use GPS")
                                    .font(.system(size: 16, weight: .medium))
                                    .foregroundColor(.primary)
                                Spacer()
                                Toggle("", isOn: Binding(
                                    get: { PrayerPreferences.useGps() },
                                    set: { viewModel.toggleGps(enabled: $0) }
                                ))
                                .labelsHidden()
                            }
                            .padding(16)
                            
                            // Manual Location Button (only if GPS is OFF)
                            if !PrayerPreferences.useGps() {
                                Divider().padding(.leading, 16)
                                
                                Button(action: {
                                    showingManualLocation = true
                                }) {
                                    HStack {
                                        Text("Edit Location Manually")
                                            .font(.system(size: 16, weight: .medium))
                                            .foregroundColor(.blue)
                                        Spacer()
                                        Image(systemName: "chevron.right")
                                            .foregroundColor(.gray)
                                            .font(.system(size: 14))
                                    }
                                    .padding(16)
                                }
                                .sheet(isPresented: $showingManualLocation) {
                                    ManualLocationView(viewModel: viewModel)
                                }
                            }
                        }
                        .background(Color.white)
                        .cornerRadius(16)
                        .shadow(color: Color.black.opacity(0.05), radius: 10, x: 0, y: 2)
                        .padding(.horizontal, 20)
                            
                        // Calculation Method Section
                        
                        // Calculation Method Section
                        Text("Calculation Method")
                            .font(.title3)
                            .fontWeight(.bold)
                            .padding(.top, 10)
                            .padding(.horizontal, 20)
                        
                        VStack(spacing: 0) {
                            CalculationMethodRow(title: "Calculation Method", isJuristic: false)
                            Text("Determines Fajr and Isha angles. Default is MWL.")
                                .font(.caption)
                                .foregroundColor(.gray)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(.horizontal, 16)
                                .padding(.bottom, 8)
                                
                            Divider().padding(.leading, 20)
                            
                            CalculationMethodRow(title: "Asr Method (Juristic)", isJuristic: true)
                             Text("Standard (Shafi, Maliki, Hanbali) uses shadow factor 1. Hanafi uses shadow factor 2 (later Asr).")
                                .font(.caption)
                                .foregroundColor(.gray)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(.horizontal, 16)
                                .padding(.bottom, 8)
                        }
                        .background(Color.white)
                        .cornerRadius(16)
                        .shadow(color: Color.black.opacity(0.05), radius: 10, x: 0, y: 2)
                        .padding(.horizontal, 20)
                        
                        Text("Prayer Notifications")
                            .font(.title3)
                            .fontWeight(.bold)
                            .padding(.top, 20)
                            .padding(.horizontal, 20)
                        
                        VStack(spacing: 0) {
                            ForEach(Array(prayerNames.enumerated()), id: \.element) { index, name in
                                NotificationSettingRow(name: name)
                                
                                if index < prayerNames.count - 1 {
                                    Divider()
                                        .padding(.leading, 20)
                                }
                            }
                        }
                        .background(Color.white)
                        .cornerRadius(16)
                        .shadow(color: Color.black.opacity(0.05), radius: 10, x: 0, y: 2)
                        .padding(.horizontal, 20)
                        
                        // Adzan Sound Toggle
                        VStack(spacing: 0) {
                            HStack {
                                Text("Play Adzan Sound")
                                    .font(.system(size: 16, weight: .medium))
                                    .foregroundColor(.primary)
                                
                                Spacer()
                                
                                Toggle("", isOn: Binding(
                                    get: { PrayerPreferences.isAdzanSoundEnabled() },
                                    set: { newValue in
                                        PrayerPreferences.saveAdzanSoundEnabled(newValue)
                                        let impactMed = UIImpactFeedbackGenerator(style: .medium)
                                        impactMed.impactOccurred()
                                    }
                                ))
                                .labelsHidden()
                            }
                            .padding(16)
                            
                            Divider()
                                .padding(.leading, 16)
                                
                            Text("If disabled, the default system notification sound will be used.")
                                .font(.caption)
                                .foregroundColor(.gray)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(16)
                            
                            if !isNotificationPermissionGranted {
                                Divider()
                                    .padding(.leading, 16)
                                
                                Button(action: {
                                    if let url = URL(string: UIApplication.openSettingsURLString) {
                                        UIApplication.shared.open(url)
                                    }
                                }) {
                                    Text("Notification permission is disabled. Tap here to enable in Settings.")
                                        .font(.caption)
                                        .fontWeight(.bold)
                                        .foregroundColor(.red)
                                        .frame(maxWidth: .infinity, alignment: .leading)
                                        .padding(16)
                                }
                            }
                            
                            Divider()
                                .padding(.leading, 16)
                                
                            Button(action: {
                                NotificationManager.shared.testNotification()
                                let impactMed = UIImpactFeedbackGenerator(style: .medium)
                                impactMed.impactOccurred()
                            }) {
                                Text("Test Notification (5s)")
                                    .font(.system(size: 16, weight: .medium))
                                    .foregroundColor(isNotificationPermissionGranted ? .blue : .gray)
                                    .padding(16)
                                    .frame(maxWidth: .infinity)
                            }
                            .disabled(!isNotificationPermissionGranted)
                            .opacity(isNotificationPermissionGranted ? 1.0 : 0.6)
                        }
                        .background(Color.white)
                        .cornerRadius(16)
                        .shadow(color: Color.black.opacity(0.05), radius: 10, x: 0, y: 2)
                        .padding(.horizontal, 20)

                        Text("Prayer Time Corrections")
                            .font(.title3)
                            .fontWeight(.bold)
                            .padding(.top, 10)
                            .padding(.horizontal, 20)
                        
                        VStack(spacing: 0) {
                            ForEach(Array(prayerNames.enumerated()), id: \.element) { index, name in
                                CorrectionRow(name: name)
                                
                                if index < prayerNames.count - 1 {
                                    Divider()
                                        .padding(.leading, 20)
                                }
                            }
                        }
                        .background(Color.white)
                        .cornerRadius(16)
                        .shadow(color: Color.black.opacity(0.05), radius: 10, x: 0, y: 2)
                        .padding(.horizontal, 20)
                        
                        Text("Changes are applied automatically.")
                            .font(.caption)
                            .foregroundColor(.gray)
                            .padding(.horizontal, 24)
                        
                        Spacer()
                    }
                    .padding(.bottom, 40)
                }
            }
        }
        .onAppear {
            checkNotificationStatus()
        }
        .onDisappear {
            viewModel.fetchPrayers()
        }
    }
    
    private func checkNotificationStatus() {
        UNUserNotificationCenter.current().getNotificationSettings { settings in
            DispatchQueue.main.async {
                self.isNotificationPermissionGranted = (settings.authorizationStatus == .authorized || settings.authorizationStatus == .provisional)
            }
        }
    }
}

struct NotificationSettingRow: View {
    let name: String
    @State private var isEnabled: Bool = true
    
    var body: some View {
        HStack {
            Text(name)
                .font(.system(size: 16, weight: .medium))
                .foregroundColor(.primary)
            
            Spacer()
            
            Toggle("", isOn: $isEnabled)
                .labelsHidden()
                .onChange(of: isEnabled) { newValue in
                    PrayerPreferences.saveNotificationEnabled(for: name, enabled: newValue)
                    let impactMed = UIImpactFeedbackGenerator(style: .medium)
                    impactMed.impactOccurred()
                }
        }
        .padding(.vertical, 12)
        .padding(.horizontal, 16)
        .onAppear {
            isEnabled = PrayerPreferences.getNotificationEnabled(for: name)
        }
    }
}

struct CorrectionRow: View {
    let name: String
    @State private var offset: Int = 0
    
    var body: some View {
        HStack {
            Text(name)
                .font(.system(size: 16, weight: .medium))
                .foregroundColor(.primary)
            
            Spacer()
            
            HStack(spacing: 12) {
                // Decrement Button
                Button(action: {
                    updateOffset(by: -1)
                }) {
                    Image(systemName: "minus")
                        .font(.system(size: 14, weight: .bold))
                        .foregroundColor(.black.opacity(0.7))
                        .frame(width: 32, height: 32)
                        .background(Color.gray.opacity(0.1))
                        .clipShape(Circle())
                }
                .buttonStyle(PlainButtonStyle()) // Quick fix for list-like interactions if needed
                
                // Value text
                Text("\(offset > 0 ? "+" : "")\(offset) min")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(offset == 0 ? .gray : (offset > 0 ? .greenPrimary : .red))
                    .frame(width: 60, alignment: .center)
                
                // Increment Button
                Button(action: {
                    updateOffset(by: 1)
                }) {
                    Image(systemName: "plus")
                        .font(.system(size: 14, weight: .bold))
                        .foregroundColor(.black.opacity(0.7))
                        .frame(width: 32, height: 32)
                        .background(Color.gray.opacity(0.1))
                        .clipShape(Circle())
                }
                .buttonStyle(PlainButtonStyle())
            }
            .padding(4)
            .background(Color.gray.opacity(0.05))
            .cornerRadius(20)
        }
        .padding(.vertical, 16)
        .padding(.horizontal, 16)
        .onAppear {
            offset = PrayerPreferences.getCorrection(for: name)
        }
    }
    
    private func updateOffset(by value: Int) {
        let newOffset = offset + value
        // Limit range if desired, e.g. -60 to 60
        if newOffset >= -60 && newOffset <= 60 {
            offset = newOffset
            PrayerPreferences.saveCorrection(for: name, minutes: offset)
            
            // Haptic
            let impactMed = UIImpactFeedbackGenerator(style: .medium)
            impactMed.impactOccurred()
        }
    }
}

struct CalculationMethodRow: View {
    let title: String
    let isJuristic: Bool
    @State private var showingSheet = false
    @State private var currentMethod: String = ""
    
    var body: some View {
        Button(action: {
            showingSheet = true
        }) {
            HStack {
                VStack(alignment: .leading, spacing: 4) {
                    Text(title)
                        .font(.system(size: 16, weight: .medium))
                        .foregroundColor(.primary)
                    
                    Text(currentMethod)
                        .font(.caption)
                        .foregroundColor(.greenPrimary)
                }
                
                Spacer()
                
                Image(systemName: "chevron.right")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(.gray)
            }
            .padding(16)
        }
        .onAppear {
            refreshSelection()
        }
        .sheet(isPresented: $showingSheet, onDismiss: { refreshSelection() }) {
            NavigationView {
                List {
                    if isJuristic {
                        ForEach(JuristicMethod.allCases) { method in
                            Button(action: {
                                PrayerPreferences.saveJuristicMethod(method.rawValue)
                                showingSheet = false
                            }) {
                                HStack {
                                    Text(method.rawValue)
                                        .foregroundColor(.primary)
                                    Spacer()
                                    if method.rawValue == currentMethod {
                                        Image(systemName: "checkmark")
                                            .foregroundColor(.greenPrimary)
                                    }
                                }
                            }
                        }
                    } else {
                        ForEach(CalculationMethod.allCases) { method in
                            Button(action: {
                                PrayerPreferences.saveCalculationMethod(method.rawValue)
                                showingSheet = false
                            }) {
                                HStack {
                                    VStack(alignment: .leading) {
                                        Text(method.displayName)
                                            .fontWeight(.medium)
                                            .foregroundColor(.primary)
                                        
                                        let p = PrayerTimeCalculator.getParameters(for: method)
                                        let desc = "Fajr \(p.fajrAngle)°, Isha \(p.ishaAngle == 0 ? "\(p.ishaInterval)m" : "\(p.ishaAngle)°")"
                                        Text(desc)
                                            .font(.caption)
                                            .foregroundColor(.gray)
                                    }
                                    Spacer()
                                    if method.rawValue == currentMethod {
                                        Image(systemName: "checkmark")
                                            .foregroundColor(.greenPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
                .navigationTitle("Select Method")
                .navigationBarItems(leading: Button("Cancel") { showingSheet = false })
            }
        }
    }
    
    private func refreshSelection() {
        if isJuristic {
            currentMethod = PrayerPreferences.getJuristicMethod()
        } else {
            let raw = PrayerPreferences.getCalculationMethod()
            if let method = CalculationMethod(rawValue: raw) {
                currentMethod = method.displayName
                // Append params for extra detail if needed, or just keep name clean
            } else {
                currentMethod = raw
            }
        }
    }
}
