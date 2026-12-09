import SwiftUI

struct QuranHeader<Actions: View>: View {
    let title: String
    var onBack: (() -> Void)? = nil
    var titleContent: (() -> AnyView)? = nil
    @ViewBuilder let actions: Actions
    
    var body: some View {
        ZStack {
            LinearGradient(
                gradient: Gradient(colors: [.greenPrimary, .greenSecondary]),
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            
            VStack(spacing: 0) {
                Spacer().frame(height: 50) // Adjust for status bar
                
                HStack {
                    if let onBack = onBack {
                        Button(action: onBack) {
                            Image(systemName: "arrow.left")
                                .foregroundColor(.white)
                                .font(.headline)
                        }
                    } else {
                        Spacer().frame(width: 12)
                    }
                    
                    if let titleContent = titleContent {
                        titleContent()
                            .frame(maxWidth: .infinity, alignment: .leading)
                    } else {
                        Text(title)
                            .font(.system(size: 20, weight: .bold))
                            .foregroundColor(.white)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    
                    actions
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 16)
            }
        }
        .frame(height: 100)
    }
}

extension QuranHeader where Actions == EmptyView {
    init(title: String, onBack: (() -> Void)? = nil, titleContent: (() -> AnyView)? = nil) {
        self.init(title: title, onBack: onBack, titleContent: titleContent, actions: { EmptyView() })
    }
}
