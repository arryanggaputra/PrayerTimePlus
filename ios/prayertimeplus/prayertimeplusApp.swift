//
//  prayertimeplusApp.swift
//  prayertimeplus
//
//  Created by Arryangga Putra on 07-01-2026.
//

import SwiftUI

@main
struct prayertimeplusApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var appDelegate
    @State private var showSplash = true
    @State private var isOnboardingCompleted = PrayerPreferences.isOnboardingCompleted()

    init() {
        TipJarStore.shared.startObservingTransactions()
    }

    var body: some Scene {
        WindowGroup {
            if showSplash {
                SplashScreen()
                    .onAppear {
                        DispatchQueue.main.asyncAfter(deadline: .now() + 2.0) {
                            withAnimation {
                                showSplash = false
                            }
                        }
                    }
            } else {
                if !isOnboardingCompleted {
                    OnboardingView {
                        withAnimation {
                            isOnboardingCompleted = true
                        }
                    }
                } else {
                    ContentView()
                }
            }
        }
    }
}
