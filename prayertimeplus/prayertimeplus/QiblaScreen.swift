import SwiftUI
import CoreLocation

struct QiblaScreen: View {
    @ObservedObject var viewModel: PrayerViewModel
    @StateObject private var compass = CompassManager()
    
    @State private var qiblaDirection: Double = 0
    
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
                    .stroke(isAligned ? Color.green : Color.gray.opacity(0.2), lineWidth: 2)
                    .frame(width: 300, height: 300)
                    .shadow(color: isAligned ? .green.opacity(0.8) : .clear, radius: 10)
                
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
            // .animation(.linear(duration: 0.1), value: compass.heading) // Faster, linear animation for smoothed data
            
            
            Text("Qibla: \(Int(qiblaDirection))°")
                .font(.title)
                .foregroundColor(isAligned ? .green : .greenPrimary)
                .padding(.top, 40)
                .shadow(color: isAligned ? .green.opacity(0.8) : .clear, radius: 10)
            
            Text(isAligned ? "You are facing the Qibla" : "Rotate phone to align")
                .font(.footnote)
                .foregroundColor(isAligned ? .green : .secondary)
//                .padding(.top, 8)
                .animation(.easeInOut, value: isAligned)
            
            Spacer()
        }
        .onAppear {
             // Compass manager auto starts
            qiblaDirection = calculateQiblaDirection(
                    lat: viewModel.latitude,
                    lon: viewModel.longitude
            )
            hapticGenerator.prepare()

        }
        .onChange(of: compass.heading) { newHeading in
            checkAlignment(heading: newHeading)
        }
    }
    
    @State private var isAligned = false
    private let hapticGenerator = UIImpactFeedbackGenerator(style: .medium)
    
    func checkAlignment(heading: Double) {
        // Calculate difference between heading and qiblaDirection
        // Note: Compass heading is 0 at North, increasing clockwise.
        // Qibla direction is also degrees from North clockwise.
        // We want the phone's top to point to Qibla.
        // Actually, the current UI simply rotates the compass rose so North is correct.
        // The Qibla arrow is at `qiblaDirection` on the rose.
        // If the user aligns the phone with Qibla, the Qibla arrow should be pointing UP (0 degrees relative to phone).
        // The compass rose is rotated by `-heading`. The Qibla arrow is at `qiblaDirection` relative to the rose.
        // So the Qibla arrow's angle relative to the phone is `qiblaDirection - heading`.
        // We want this to be close to 0 (UP).
        
        let relativeAngle = qiblaDirection - heading
        let normalizedAngle = (relativeAngle.truncatingRemainder(dividingBy: 360) + 360).truncatingRemainder(dividingBy: 360)
        
        // Check if close to 0 (e.g., within 5 degrees)
        // 0 is up. 360 is up.
        let threshold: Double = 3
        let aligned = normalizedAngle < threshold || normalizedAngle > (360 - threshold)
        
        if aligned != isAligned {
            // Status changed (entered or left alignment)
            hapticGenerator.impactOccurred()
            isAligned = aligned
        }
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

