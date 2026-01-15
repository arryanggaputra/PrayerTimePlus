//
//  AppIntent.swift
//  Prayer Time Plus Widget
//
//  Created by Arryangga Putra on 07-01-2026.
//

import WidgetKit
import AppIntents

@available(iOS 17.0, *)
struct ConfigurationAppIntent: WidgetConfigurationIntent {
    static var title: LocalizedStringResource { "Configuration" }
    static var description: IntentDescription { "This is an example widget." }

    // An example configurable parameter.
    // @Parameter(title: "Favorite Emoji", default: "😃")
    // var favoriteEmoji: String
}
