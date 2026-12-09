import SwiftUI
import UserNotifications

struct NotificationSettingsView: View {
    @ObservedObject var viewModel: PrayerViewModel
    let prayerNames = ["Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"]
    @State private var isNotificationPermissionGranted: Bool = true
    @Environment(\.presentationMode) var presentationMode
    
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
                    
                    HStack {
                        Button(action: {
                            presentationMode.wrappedValue.dismiss()
                        }) {
                            Image(systemName: "chevron.left")
                                .font(.system(size: 18, weight: .semibold))
                                .foregroundColor(.white)
                        }
                        .padding(.leading, 20)
                        
                        Spacer()
                        
                        Text("Prayer Notifications")
                            .font(.headline)
                            .foregroundColor(.white)
                        
                        Spacer()
                        
                        Color.clear
                            .frame(width: 44)
                            .padding(.trailing, 20)
                    }
                    .padding(.top, 50)
                    .padding(.bottom, 10)
                }
                .frame(height: 100)
                
                ScrollView {
                    VStack(spacing: 20) {
                        // Prayer Toggles
                        VStack(spacing: 0) {
                            ForEach(Array(prayerNames.enumerated()), id: \.element) { index, name in
                                NotificationSettingRow(name: name, viewModel: viewModel)
                                
                                if index < prayerNames.count - 1 {
                                    Divider()
                                        .padding(.leading, 20)
                                }
                            }
                        }
                        .background(Color.white)
                        .cornerRadius(16)
                        .shadow(color: Color.black.opacity(0.05), radius: 10, x: 0, y: 2)
                        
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
                                            
                                            // Reschedule to update sound
                                            viewModel.scheduleNotifications()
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
                        }
                        .padding(20)
                        .padding(.top, 10)
                    }
                }
                .edgesIgnoringSafeArea(.top)
            }
            .navigationBarHidden(true)
            .onAppear {
                checkNotificationStatus()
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
    
    // MARK: - Notification Setting Row
    struct NotificationSettingRow: View {
        let name: String
        @ObservedObject var viewModel: PrayerViewModel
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
                        
                        // Reschedule to reflect changes
                        viewModel.scheduleNotifications()
                    }
            }
            .padding(.vertical, 12)
            .padding(.horizontal, 16)
            .onAppear {
                isEnabled = PrayerPreferences.getNotificationEnabled(for: name)
            }
        }
    }
