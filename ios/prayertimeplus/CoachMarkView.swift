import SwiftUI

/// Coach mark tooltip view for first-time Prayer Tracker users
struct CoachMarkView: View {
    let message: String
    let onDismiss: () -> Void
    
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Image(systemName: "hand.tap.fill")
                    .foregroundColor(.greenPrimary)
                
                Text(message)
                    .font(.caption)
                    .foregroundColor(.primary)
                    .multilineTextAlignment(.leading)
                
                Spacer()
                
                Button(action: onDismiss) {
                    Image(systemName: "xmark.circle.fill")
                        .foregroundColor(.gray.opacity(0.6))
                        .font(.system(size: 18))
                }
            }
        }
        .padding(12)
        .background(
            RoundedRectangle(cornerRadius: 12)
                .fill(Color.white)
                .shadow(color: Color.black.opacity(0.15), radius: 8, x: 0, y: 4)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 12)
                .stroke(Color.greenPrimary.opacity(0.3), lineWidth: 2)
        )
        .padding(.horizontal, 16)
        .transition(.scale.combined(with: .opacity))
    }
}

/// Overlay container for coach mark with pointer
struct CoachMarkOverlay: View {
    let message: String
    let onDismiss: () -> Void
    
    var body: some View {
        VStack(spacing: 0) {
            Spacer().frame(height: 420) // Position below header
            
            CoachMarkView(message: message, onDismiss: onDismiss)
            
            Spacer()
        }
    }
}
