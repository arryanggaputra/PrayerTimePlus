import SwiftUI

struct LocationSettingsView: View {
    @ObservedObject var viewModel: PrayerViewModel
    @State private var showingManualLocation = false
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
                        
                        Text("Location")
                            .font(.headline)
                            .foregroundColor(.white)
                        
                        Spacer()
                        
                        // Invisible spacer for centering
                        Color.clear
                            .frame(width: 44)
                            .padding(.trailing, 20)
                    }
                    .padding(.top, 50) // Status bar padding
                    .padding(.bottom, 10)
                }
                .frame(height: 100)
                
                ScrollView {
                    VStack(spacing: 20) {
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
                    }
                    .padding(20)
                    .padding(.top, 10)
                }
            }
            .edgesIgnoringSafeArea(.top)
        }
        .navigationBarHidden(true)
    }
}
