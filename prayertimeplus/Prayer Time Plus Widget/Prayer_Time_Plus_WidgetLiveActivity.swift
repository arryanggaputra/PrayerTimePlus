//
//  Prayer_Time_Plus_WidgetLiveActivity.swift
//  Prayer Time Plus Widget
//
//  Created by Arryangga Putra on 07-01-2026.
//

import ActivityKit
import WidgetKit
import SwiftUI

struct Prayer_Time_Plus_WidgetAttributes: ActivityAttributes {
    public struct ContentState: Codable, Hashable {
        // Dynamic stateful properties about your activity go here!
        var emoji: String
    }

    // Fixed non-changing properties about your activity go here!
    var name: String
}

struct Prayer_Time_Plus_WidgetLiveActivity: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: Prayer_Time_Plus_WidgetAttributes.self) { context in
            // Lock screen/banner UI goes here
            VStack {
                Text("Hello \(context.state.emoji)")
            }
            .activityBackgroundTint(Color.cyan)
            .activitySystemActionForegroundColor(Color.black)

        } dynamicIsland: { context in
            DynamicIsland {
                // Expanded UI goes here.  Compose the expanded UI through
                // various regions, like leading/trailing/center/bottom
                DynamicIslandExpandedRegion(.leading) {
                    Text("Leading")
                }
                DynamicIslandExpandedRegion(.trailing) {
                    Text("Trailing")
                }
                DynamicIslandExpandedRegion(.bottom) {
                    Text("Bottom \(context.state.emoji)")
                    // more content
                }
            } compactLeading: {
                Text("L")
            } compactTrailing: {
                Text("T \(context.state.emoji)")
            } minimal: {
                Text(context.state.emoji)
            }
            .widgetURL(URL(string: "http://www.apple.com"))
            .keylineTint(Color.red)
        }
    }
}

extension Prayer_Time_Plus_WidgetAttributes {
    fileprivate static var preview: Prayer_Time_Plus_WidgetAttributes {
        Prayer_Time_Plus_WidgetAttributes(name: "World")
    }
}

extension Prayer_Time_Plus_WidgetAttributes.ContentState {
    fileprivate static var smiley: Prayer_Time_Plus_WidgetAttributes.ContentState {
        Prayer_Time_Plus_WidgetAttributes.ContentState(emoji: "😀")
     }
     
     fileprivate static var starEyes: Prayer_Time_Plus_WidgetAttributes.ContentState {
         Prayer_Time_Plus_WidgetAttributes.ContentState(emoji: "🤩")
     }
}

#Preview("Notification", as: .content, using: Prayer_Time_Plus_WidgetAttributes.preview) {
   Prayer_Time_Plus_WidgetLiveActivity()
} contentStates: {
    Prayer_Time_Plus_WidgetAttributes.ContentState.smiley
    Prayer_Time_Plus_WidgetAttributes.ContentState.starEyes
}
