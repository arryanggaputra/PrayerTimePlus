import SwiftUI

struct CalculationMethodList: View {
    @Binding var selectedMethod: String // Raw Value
    var onMethodSelected: (String) -> Void
    
    var body: some View {
        VStack(spacing: 8) {
            ForEach(CalculationMethod.allCases) { method in
                Button(action: {
                    onMethodSelected(method.rawValue)
                }) {
                    HStack {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(method.displayName)
                                .font(.body)
                                .fontWeight(.medium)
                                .foregroundColor(selectedMethod == method.rawValue ? .greenPrimary : .primary)
                                .multilineTextAlignment(.leading)
                            
                            let p = PrayerTimeCalculator.getParameters(for: method)
                            let desc = "Fajr \(p.fajrAngle)°, Isha \(p.ishaAngle == 0 ? "\(p.ishaInterval)m" : "\(p.ishaAngle)°")"
                            Text(desc)
                                .font(.caption)
                                .foregroundColor(.gray)
                        }
                        
                        Spacer()
                        
                        // Check logic: Compare rawValue
                        if selectedMethod == method.rawValue {
                            Image(systemName: "checkmark")
                                .foregroundColor(.greenPrimary)
                        }
                    }
                    .padding()
                    .background(selectedMethod == method.rawValue ? Color.greenPrimary.opacity(0.1) : Color.clear)
                    .cornerRadius(12)
                }
                .buttonStyle(PlainButtonStyle())
            }
        }
        .padding(.horizontal, 4)
    }
}
