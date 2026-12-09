import SwiftUI

struct CalculationMethodSettingsView: View {
    @ObservedObject var viewModel: PrayerViewModel
    @Environment(\.presentationMode) var presentationMode
    
    @State private var selectedJuristic = PrayerPreferences.getJuristicMethod()
    @State private var selectedCalc = PrayerPreferences.getCalculationMethod()
    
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
                    VStack(alignment: .leading, spacing: 24) {
                        
                        // Juristic Section
                        VStack(alignment: .leading, spacing: 10) {
                            Text("Asr Method (Juristic)")
                                .font(.headline)
                                .foregroundColor(.primary)
                                .padding(.horizontal)
                            
                            VStack(spacing: 8) {
                                ForEach(JuristicMethod.allCases) { method in
                                    Button(action: {
                                        PrayerPreferences.saveJuristicMethod(method.rawValue)
                                        selectedJuristic = method.rawValue
                                        viewModel.fetchPrayers()
                                    }) {
                                        HStack {
                                            Text(method == .STANDARD ? "Standard (Shafi, Maliki, Hanbali)" : "Hanafi")
                                                .font(.body)
                                                .foregroundColor(selectedJuristic == method.rawValue ? .greenPrimary : .primary)
                                                .multilineTextAlignment(.leading)
                                            Spacer()
                                             if selectedJuristic == method.rawValue {
                                                Image(systemName: "checkmark")
                                                    .foregroundColor(.greenPrimary)
                                            }
                                        }
                                        .padding()
                                        .background(selectedJuristic == method.rawValue ? Color.greenPrimary.opacity(0.1) : Color.clear)
                                        .cornerRadius(12)
                                    }
                                    .buttonStyle(PlainButtonStyle())
                                }
                            }
                            .padding(10)
                            .background(Color.white)
                            .cornerRadius(16)
                            .shadow(color: Color.black.opacity(0.05), radius: 5, x: 0, y: 2)
                            .padding(.horizontal)
                        }
                        
                        // Calculation Method Section
                        VStack(alignment: .leading, spacing: 10) {
                            Text("Calculation Method")
                                .font(.headline)
                                .foregroundColor(.primary)
                                .padding(.horizontal)
                                
                            VStack {
                                CalculationMethodList(
                                    selectedMethod: $selectedCalc,
                                    onMethodSelected: { method in
                                         PrayerPreferences.saveCalculationMethod(method)
                                         selectedCalc = method
                                         viewModel.fetchPrayers()
                                    }
                                )
                            }
                            .padding(10)
                            .background(Color.white)
                            .cornerRadius(16)
                            .shadow(color: Color.black.opacity(0.05), radius: 5, x: 0, y: 2)
                            .padding(.horizontal)
                        }
                        
                        Spacer().frame(height: 50)
                    }
                    .padding(.top, 20)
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
