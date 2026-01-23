import SwiftUI

struct CalculationMethodSettingsView: View {
    @ObservedObject var viewModel: PrayerViewModel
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
                        
                        Text("Calculation Method")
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
                    }
                    .padding(20)
                    .padding(.top, 10)
                }
            }
            .edgesIgnoringSafeArea(.top)
        }
        .navigationBarHidden(true)
        .onDisappear {
            viewModel.fetchPrayers()
        }
    }
}

// MARK: - Calculation Method Row (reused from original)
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
            } else {
                currentMethod = raw
            }
        }
    }
}
