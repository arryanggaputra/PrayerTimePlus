import SwiftUI
import CoreLocation

struct QiblaScreen: View {
    @ObservedObject var viewModel: PrayerViewModel
    @StateObject private var compass = CompassManager()
    
    var qiblaDirection: Double {
        calculateQiblaDirection(lat: viewModel.latitude, lon: viewModel.longitude)
    }
    
    var body: some View {
        VStack {
            Text("Qibla Compass")
                .font(.title2)
                .bold()
                .padding(.top, 60)
            
            Text(viewModel.locationText)
                .foregroundColor(.gray)
            
            Spacer()
            
            ZStack {
                // Compass Rose
                Circle()
                    .stroke(Color.gray.opacity(0.2), lineWidth: 2)
                    .frame(width: 300, height: 300)
                
                ForEach(0..<4) { i in
                    VStack {
                        Text(getCardinal(i))
                            .fontWeight(.bold)
                            .foregroundColor(i == 0 ? .red : .primary)
                        Spacer()
                    }
                    .rotationEffect(.degrees(Double(i) * 90))
                }
                .frame(width: 300, height: 300)
                
                // Qibla Indicator (Green Arrow)
                // The arrow should point to Qibla relative to the Compass Rose
                // If compass rose is rotated by -heading, then north is at 0 degrees visually (if phone is north)
                // Wait, standard compass UI: Phone is fixed. Compass Rose rotates to show North.
                // Qibla arrow is fixed relative to Compass Rose? No.
                
                // Implementation:
                // ZStack rotates by -heading. This makes North point to actual North.
                // Qibla Arrow is placed at angle `qiblaDirection`.
                
                // Qibla Pointer
                VStack {
                    Image(systemName: "location.north.fill")
                        .resizable()
                        .frame(width: 30, height: 30)
                        .foregroundColor(.greenPrimary)
                    Spacer()
                }
                .frame(height: 260) // Slightly inside the circle
                .rotationEffect(.degrees(qiblaDirection)) // Relative to North (which is at 0 in the rotated container)
            }
            .rotationEffect(.degrees(-compass.heading)) // Rotate entire compass so North matches actual North
            .animation(.easeInOut(duration: 0.2), value: compass.heading)
            
            Text("Qibla: \(Int(qiblaDirection))°")
                .font(.title)
                .foregroundColor(.greenPrimary)
                .padding(.top, 40)
            
            Spacer()
        }
        .onAppear {
             // Compass manager auto starts
        }
    }
    
    func getCardinal(_ i: Int) -> String {
        switch i {
        case 0: return "N"
        case 1: return "E"
        case 2: return "S"
        case 3: return "W"
        default: return ""
        }
    }
    
    func calculateQiblaDirection(lat: Double, lon: Double) -> Double {
        let kaabaLat = 21.4225
        let kaabaLon = 39.8262
        
        let phiK = kaabaLat * .pi / 180.0
        let lambdaK = kaabaLon * .pi / 180.0
        let phi = lat * .pi / 180.0
        let lambda = lon * .pi / 180.0
        
        let psi = 180.0 / .pi * atan2(sin(lambdaK - lambda), cos(phi) * tan(phiK) - sin(phi) * cos(lambdaK - lambda))
        return round(psi < 0 ? psi + 360 : psi)
    }
    
    func startHeadingUpdates() {
        // Need a heading delegate helper since SwiftUI doesn't support it directly easily within View
        // For now, assuming standard headings work.
    }
}
