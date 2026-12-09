import SwiftUI

struct LocationDeniedView: View {
    @ObservedObject var viewModel: PrayerViewModel
    @State private var showingManualLocation = false
    
    var body: some View {
        VStack(spacing: 20) {
            Spacer()
            
            Image(systemName: "location.slash.circle.fill")
                .font(.system(size: 80))
                .foregroundColor(.greenPrimary)
                .padding(.bottom, 10)
            
            Text("Location Access Required")
                .font(.title2)
                .fontWeight(.bold)
                .foregroundColor(.primary)
            
            Text("We need access to your location to calculate accurate prayer times for your area.")
                .font(.body)
                .multilineTextAlignment(.center)
                .foregroundColor(.secondary)
                .padding(.horizontal, 40)
            
            Button(action: {
                if let url = URL(string: UIApplication.openSettingsURLString) {
                    UIApplication.shared.open(url)
                }
            }) {
                Text("Open Settings")
                    .fontWeight(.semibold)
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .padding()
                    .background(LinearGradient(gradient: Gradient(colors: [.greenPrimary, .greenSecondary]), startPoint: .leading, endPoint: .trailing))
                    .cornerRadius(12)
                    .shadow(color: .greenPrimary.opacity(0.3), radius: 5, x: 0, y: 3)
            }
            .padding(.horizontal, 32)
            .padding(.top, 16)
            
            Spacer()

            Button(action: {
                showingManualLocation = true
            }) {
                Text("Enter Location Manually")
                    .fontWeight(.semibold)
                    .foregroundColor(.greenPrimary)
                    .frame(maxWidth: .infinity)
                    .padding()
                    .overlay(
                        RoundedRectangle(cornerRadius: 12)
                            .stroke(Color.greenPrimary, lineWidth: 2)
                    )
            }
            .padding(.horizontal, 32)
            .sheet(isPresented: $showingManualLocation) {
                ManualLocationView(viewModel: viewModel)
            }
            
            Spacer()
        }
        .background(Color.white.edgesIgnoringSafeArea(.all))
    }
}

struct LocationDeniedView_Previews: PreviewProvider {
    static var previews: some View {
        LocationDeniedView(viewModel: PrayerViewModel())
    }
}
