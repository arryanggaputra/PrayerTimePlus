//
//  SplashScreen.swift
//  prayertimeplus
//
//  Created by Arryangga Putra on 07-01-2026.
//

import SwiftUI

struct SplashScreen: View {
    @State private var size = 0.8
    @State private var opacity = 0.5
    
    var body: some View {
        ZStack {
            Color.greenPrimary.ignoresSafeArea()
            
            VStack {
                if let icon = Bundle.main.icon {
                    Image(uiImage: icon)
                        .resizable()
                        .scaledToFit()
                        .frame(width: 120, height: 120)
                        .cornerRadius(24) // App icons usually have rounded corners
                        .shadow(radius: 10)
                } else {
                    // Fallback if icon fetch fails
                   Image(systemName: "moon.stars.fill")
                        .font(.system(size: 80))
                        .foregroundColor(.goldAccent)
                    
                    Text("PrayerTimePlus")
                        .font(.largeTitle)
                        .fontWeight(.bold)
                        .foregroundColor(.goldAccent)
                        .padding(.top, 10)
                }
            }
            .scaleEffect(size)
            .opacity(opacity)
            .onAppear {
                withAnimation(.easeIn(duration: 1.2)) {
                    self.size = 1.0
                    self.opacity = 1.0
                }
            }
        }
    }
}

// Helper to fetch App Icon
extension Bundle {
    var icon: UIImage? {
        if let icons = infoDictionary?["CFBundleIcons"] as? [String: Any],
           let primaryIcon = icons["CFBundlePrimaryIcon"] as? [String: Any],
           let iconFiles = primaryIcon["CFBundleIconFiles"] as? [String],
           let lastIcon = iconFiles.last {
            return UIImage(named: lastIcon)
        }
        return nil
    }
}

#Preview {
    SplashScreen()
}
