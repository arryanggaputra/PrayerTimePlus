import SwiftUI

struct PrayerCorrectionsView: View {
    @ObservedObject var viewModel: PrayerViewModel
    let prayerNames = ["Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"]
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
                        
                        Text("Prayer Time Corrections")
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
                        
                        Text("Changes are applied automatically.")
                            .font(.caption)
                            .foregroundColor(.gray)
                            .padding(.horizontal, 4)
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

// MARK: - Correction Row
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
                .buttonStyle(PlainButtonStyle())
                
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
