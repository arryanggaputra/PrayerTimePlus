//
//  Prayer_Time_Plus_WidgetBundle.swift
//  Prayer Time Plus Widget
//
//  Created by Arryangga Putra on 07-01-2026.
//

import WidgetKit
import SwiftUI

@main
struct Prayer_Time_Plus_WidgetBundle: WidgetBundle {
    var body: some Widget {
        Prayer_Time_Plus_Widget()
        Prayer_Time_Grid_Widget()
        Next_Prayer_Widget()
        
        if #available(iOS 18.0, *) {
            Prayer_Time_Plus_WidgetControl()
        }
        
    }
}
